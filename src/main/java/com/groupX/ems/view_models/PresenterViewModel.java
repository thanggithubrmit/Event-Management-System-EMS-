package com.groupX.ems.view_models;

/**
 * @author 13
 */

import com.groupX.ems.models.Presenter;
import javafx.beans.property.LongProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class PresenterViewModel {

    private final LongProperty id = new SimpleLongProperty();
    private final StringProperty name = new SimpleStringProperty();
    private final StringProperty title = new SimpleStringProperty();
    private final StringProperty organization = new SimpleStringProperty();
    private final StringProperty bio = new SimpleStringProperty();
    private final StringProperty photoPath = new SimpleStringProperty();

    public PresenterViewModel() {
    }

    public PresenterViewModel(long id, String name, String title, String organization, String bio, String photoPath) {
        this.id.set(id);
        this.name.set(name);
        this.title.set(title);
        this.organization.set(organization);
        this.bio.set(bio);
        this.photoPath.set(photoPath);
    }

    public static PresenterViewModel fromPresenter(Presenter presenter) {
        if (presenter == null) {
            return new PresenterViewModel();
        }
        String title = presenter.getPresenterRole() != null ? presenter.getPresenterRole().name() : "Presenter";
        return new PresenterViewModel(
                presenter.getId(),
                presenter.getFullName(),
                title,
                "",
                presenter.getBio(),
                "/images/default-presenter.png"
        );
    }

    public long getId() {
        return id.get();
    }

    public LongProperty idProperty() {
        return id;
    }

    public String getName() {
        return name.get();
    }

    public StringProperty nameProperty() {
        return name;
    }

    public String getTitle() {
        return title.get();
    }

    public StringProperty titleProperty() {
        return title;
    }

    public String getOrganization() {
        return organization.get();
    }

    public StringProperty organizationProperty() {
        return organization;
    }

    public String getBio() {
        return bio.get();
    }

    public StringProperty bioProperty() {
        return bio;
    }

    public String getPhotoPath() {
        return photoPath.get();
    }

    public StringProperty photoPathProperty() {
        return photoPath;
    }
}


