package com.groupX.ems.config;

import com.groupX.ems.controllers.AuthController;
import com.groupX.ems.controllers.AuthControllerAPI;
import com.groupX.ems.models.Presenter;
import com.groupX.ems.repositories.AuthRepository;
import com.groupX.ems.repositories.PresenterRepository;
import com.groupX.ems.services.AuthService;
import com.groupX.ems.services.EventService;
import com.groupX.ems.services.EventServiceImpl;
import com.groupX.ems.services.PresenterService;
import com.groupX.ems.services.PresenterServiceImpl;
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
import java.util.Optional;
import java.util.function.Supplier;

public class AppConfig {

    private final AuthService authService;
    private final AuthControllerAPI authControllerAPI;
    private final EventService eventService;
    private final PresenterService presenterService;
    private final Map<Class<?>, Supplier<Object>> controllerSuppliers;

    public AppConfig() {
        this.authService = new AuthService(new AuthRepository());
        AuthController authController = new AuthController(authService);
        this.authControllerAPI = new AuthControllerAPI(authController);

        this.eventService = new EventServiceImpl();
        this.presenterService = new PresenterServiceImpl(new PresenterRepository() {
            @Override
            public Optional<Presenter> findById(long id) { return Optional.empty(); }

            @Override
            public java.util.List<Presenter> findAll() { return java.util.List.of(); }

            @Override
            public Presenter save(Presenter presenter) { return presenter; }

            @Override
            public void delete(long id) { }
        });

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
        suppliers.put(MainDashboardController.class, () -> new MainDashboardController(eventService, presenterService));

        return Map.copyOf(suppliers);
    }
}