package com.groupX.ems.config;

import com.groupX.ems.controllers.AuthController;
import com.groupX.ems.controllers.AuthControllerAPI;
import com.groupX.ems.controllers.EventAdminController;
import com.groupX.ems.controllers.SystemAdminController;
import com.groupX.ems.controllers.VisitorController;
import com.groupX.ems.controllers.VisitorControllerAPI;
import com.groupX.ems.repositories.AuditLogRepository;
import com.groupX.ems.repositories.AuthRepository;
import com.groupX.ems.repositories.EventRepository;
import com.groupX.ems.repositories.NotificationRepository;
import com.groupX.ems.repositories.PersonRepository;
import com.groupX.ems.repositories.ScheduleRepository;
import com.groupX.ems.repositories.SessionRepository;
import com.groupX.ems.repositories.PresenterRepository;
import com.groupX.ems.services.AuthService;
import com.groupX.ems.services.EventAdminService;
import com.groupX.ems.services.EventService;
import com.groupX.ems.services.PresenterService;
import com.groupX.ems.services.SystemAdminService;
import com.groupX.ems.view_controllers.AttendeeDashboardController;
import com.groupX.ems.view_controllers.EventAdminDashboardController;
import com.groupX.ems.view_controllers.LoginViewController;
import com.groupX.ems.view_controllers.MainDashboardController;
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
    private final EventAdminController eventAdminController;
    private final SystemAdminController systemAdminController;
    private final Map<Class<?>, Supplier<Object>> controllerSuppliers;

    public AppConfig() {
        this.authService = new AuthService(new AuthRepository());
        AuthController authController = new AuthController(authService);
        this.authControllerAPI = new AuthControllerAPI(authController);

        var connection = DatabaseConnection.getInstance();
        EventRepository eventRepository = new EventRepository(connection);
        this.eventService = new EventService(eventRepository);

        PresenterRepository presenterRepository = new PresenterRepository(connection);
        this.presenterService = new PresenterService(presenterRepository);

        VisitorController visitorController = new VisitorController(eventService, presenterService);
        this.visitorControllerAPI = new VisitorControllerAPI(visitorController);

        // Admin wiring
        SessionRepository sessionRepository = new SessionRepository(connection);
        com.groupX.ems.repositories.TicketRepository ticketRepository = new com.groupX.ems.repositories.TicketRepository(connection);
        AuditLogRepository auditLogRepository = new AuditLogRepository(connection);
        PersonRepository personRepository = new PersonRepository();
        ScheduleRepository scheduleRepository = new ScheduleRepository(connection);
        NotificationRepository notificationRepository = new NotificationRepository(connection);

        EventAdminService eventAdminService = new EventAdminService(eventRepository, sessionRepository, ticketRepository, auditLogRepository);
        this.eventAdminController = new EventAdminController(eventAdminService);

        SystemAdminService systemAdminService = new SystemAdminService(personRepository, eventRepository, sessionRepository, ticketRepository, scheduleRepository, auditLogRepository);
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
        suppliers.put(AttendeeDashboardController.class, AttendeeDashboardController::new);
        suppliers.put(PresenterDashboardController.class, PresenterDashboardController::new);
        suppliers.put(EventAdminDashboardController.class, EventAdminDashboardController::new);
        suppliers.put(SystemAdminDashboardController.class, SystemAdminDashboardController::new);
        suppliers.put(ReportViewController.class, ReportViewController::new);
        suppliers.put(NotificationViewController.class, NotificationViewController::new);
        suppliers.put(MainDashboardController.class, () -> new MainDashboardController(visitorControllerAPI));
        suppliers.put(EventAdminDashboardController.class, EventAdminDashboardController::new);
        suppliers.put(SystemAdminDashboardController.class, SystemAdminDashboardController::new);

        return Map.copyOf(suppliers);
    }

    public EventAdminController getEventAdminController() {
        return eventAdminController;
    }

    public SystemAdminController getSystemAdminController() {
        return systemAdminController;
    }
}