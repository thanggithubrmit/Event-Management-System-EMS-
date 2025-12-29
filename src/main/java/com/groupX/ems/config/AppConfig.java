package com.groupX.ems.config;

import com.groupX.ems.controllers.AttendeeController;
import com.groupX.ems.controllers.AuthController;
import com.groupX.ems.controllers.AuthControllerAPI;
import com.groupX.ems.controllers.EventController;
import com.groupX.ems.controllers.EventControllerAPI;
import com.groupX.ems.controllers.EventAdminController;
import com.groupX.ems.controllers.PersonController;
import com.groupX.ems.controllers.PersonControllerAPI;
import com.groupX.ems.controllers.PresenterController;
import com.groupX.ems.controllers.PresenterControllerAPI;
import com.groupX.ems.controllers.SystemAdminController;
import com.groupX.ems.controllers.VisitorController;
import com.groupX.ems.controllers.VisitorControllerAPI;
import com.groupX.ems.repositories.AttendeeRepository;
import com.groupX.ems.repositories.AuditLogRepository;
import com.groupX.ems.repositories.AuthRepository;
import com.groupX.ems.repositories.EventImageRepository;
import com.groupX.ems.repositories.EventRepository;
import com.groupX.ems.repositories.NotificationRepository;
import com.groupX.ems.repositories.PersonRepository;
import com.groupX.ems.repositories.PresenterSessionRepository;
import com.groupX.ems.repositories.ScheduleRepository;
import com.groupX.ems.repositories.SessionMaterialRepository;
import com.groupX.ems.repositories.SessionRepository;
import com.groupX.ems.repositories.PresenterRepository;
import com.groupX.ems.services.AttendeeService;
import com.groupX.ems.services.AuthService;
import com.groupX.ems.services.EventImageService;
import com.groupX.ems.services.EventService;
import com.groupX.ems.services.PersonService;
import com.groupX.ems.services.PresenterService;
import com.groupX.ems.services.ReportService;
import com.groupX.ems.services.SessionService;
import com.groupX.ems.services.SystemAdminService;
import com.groupX.ems.services.TicketService;
import com.groupX.ems.view_controllers.AttendeeDashboardController;
import com.groupX.ems.view_controllers.LoginViewController;
import com.groupX.ems.view_controllers.NotificationViewController;
import com.groupX.ems.view_controllers.PresenterDashboardController;
import com.groupX.ems.view_controllers.RegisterViewController;
import com.groupX.ems.view_controllers.ReportViewController;
import com.groupX.ems.view_controllers.SystemAdminDashboardController;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public class AppConfig {

    private final AuthService authService;
    private final AuthControllerAPI authControllerAPI;
    private final EventService eventService;
    private final PresenterService presenterService;
    private final VisitorControllerAPI visitorControllerAPI;
    private final SessionService sessionService;
    private final EventController eventController;
    private final EventControllerAPI eventControllerAPI;
    private final PresenterController presenterController;
    private final PresenterControllerAPI presenterControllerAPI;
    private final PersonControllerAPI personControllerAPI;
    private final EventAdminController eventAdminController;
    private final SystemAdminController systemAdminController;
    private final AttendeeController attendeeController;
    private final TicketService ticketService;
    private final Map<Class<?>, Supplier<Object>> controllerSuppliers;

    public AppConfig() {
        this.authService = new AuthService(new AuthRepository());
        AuthController authController = new AuthController(authService);
        this.authControllerAPI = new AuthControllerAPI(authController);

        var connection = DatabaseConnection.getInstance();
        EventRepository eventRepository = new EventRepository(connection);
        this.eventService = new EventService(eventRepository);

        PresenterRepository presenterRepository = new PresenterRepository(connection);
        SessionRepository sessionRepository = new SessionRepository(connection);
        SessionMaterialRepository sessionMaterialRepository = new SessionMaterialRepository(connection);
        PresenterSessionRepository presenterSessionRepository = new PresenterSessionRepository(connection);
        this.presenterService = new PresenterService(presenterRepository, sessionRepository, presenterSessionRepository,
                sessionMaterialRepository);
        this.sessionService = new SessionService(sessionRepository, presenterSessionRepository, eventRepository);

        // Event Image wiring
        EventImageRepository eventImageRepository = new EventImageRepository(connection);
        EventImageService eventImageService = new EventImageService(eventImageRepository);

        VisitorController visitorController = new VisitorController(eventService, presenterService);
        this.visitorControllerAPI = new VisitorControllerAPI(visitorController);

        // Visitor controllers
        this.eventController = new EventController(eventService, sessionService, presenterService, eventImageService);
        this.eventControllerAPI = new EventControllerAPI(eventController);
        this.presenterController = new PresenterController(presenterService, eventService);
        this.presenterControllerAPI = new PresenterControllerAPI(presenterController);

        // Admin wiring
        com.groupX.ems.repositories.TicketRepository ticketRepository = new com.groupX.ems.repositories.TicketRepository(
                connection);
        AuditLogRepository auditLogRepository = new AuditLogRepository(connection);
        PersonRepository personRepository = new PersonRepository();
        ScheduleRepository scheduleRepository = new ScheduleRepository(connection);
        NotificationRepository notificationRepository = new NotificationRepository(connection);

        // Person (profile)
        PersonService personService = new PersonService(personRepository);
        PersonController personController = new PersonController(personService);
        this.personControllerAPI = new PersonControllerAPI(personController);

        this.ticketService = new TicketService(ticketRepository, eventRepository, sessionRepository);

        // Attendee wiring
        AttendeeRepository attendeeRepository = new AttendeeRepository(connection);
        AttendeeService attendeeService = new AttendeeService(attendeeRepository, sessionRepository, ticketRepository,
                eventRepository, personRepository);
        this.attendeeController = new AttendeeController(sessionService, ticketService, attendeeService, eventService,
                personService);

        ReportService reportService = new ReportService(eventRepository, sessionRepository, ticketRepository);
        // EventImageService already created earlier in constructor
        this.eventAdminController = new EventAdminController(eventService, sessionService, ticketService, reportService,
                personRepository, eventImageService);

        SystemAdminService systemAdminService = new SystemAdminService(personRepository, eventRepository,
                sessionRepository, ticketRepository, scheduleRepository, auditLogRepository);
        this.systemAdminController = new SystemAdminController(systemAdminService);

        this.controllerSuppliers = buildControllerSuppliers();
    }

    public Object createController(Class<?> clazz) {
        if (clazz == null) {
            throw new IllegalArgumentException("Controller class must not be null");
        }

        Supplier<Object> supplier = controllerSuppliers.get(clazz);
        if (supplier != null) {
            return supplier.get();
        }

        try {
            return clazz.getDeclaredConstructor().newInstance();
        } catch (Exception e) {
            throw new IllegalStateException("Unable to create controller for: " + clazz.getName(), e);
        }
    }

    private Map<Class<?>, Supplier<Object>> buildControllerSuppliers() {
        Map<Class<?>, Supplier<Object>> suppliers = new HashMap<>();

        suppliers.put(LoginViewController.class, () -> new LoginViewController(authControllerAPI));
        suppliers.put(RegisterViewController.class, () -> new RegisterViewController(authControllerAPI));

        // Inject AttendeeController into Dashboard
        suppliers.put(AttendeeDashboardController.class, () -> {
            AttendeeDashboardController c = new AttendeeDashboardController();
            c.setAttendeeController(attendeeController);
            return c;
        });
        suppliers.put(PresenterDashboardController.class, () -> {
            PresenterDashboardController c = new PresenterDashboardController();
            c.setPresenterController(presenterController);
            return c;
        }); // EventAdminDashboardController is loaded via RootViewController with
        // constructor args (no factory mapping here)
        suppliers.put(SystemAdminDashboardController.class, () -> {
            SystemAdminDashboardController c = new SystemAdminDashboardController();
            c.setController(systemAdminController);
            return c;
        });
        suppliers.put(ReportViewController.class, ReportViewController::new);
        suppliers.put(NotificationViewController.class, NotificationViewController::new);
        // Visitor UI now starts at root.fxml (RootViewController ->
        // LandingViewController)

        return Map.copyOf(suppliers);
    }

    public EventAdminController getEventAdminController() {
        return eventAdminController;
    }

    public SystemAdminController getSystemAdminController() {
        return systemAdminController;
    }

    public EventController getEventController() {
        return eventController;
    }

    public PresenterController getPresenterController() {
        return presenterController;
    }

    public EventControllerAPI getEventControllerAPI() {
        return eventControllerAPI;
    }

    public PresenterControllerAPI getPresenterControllerAPI() {
        return presenterControllerAPI;
    }

    public PersonControllerAPI getPersonControllerAPI() {
        return personControllerAPI;
    }
}