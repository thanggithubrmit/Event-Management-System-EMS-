package com.group3.ems.view_models;

/**
 * @author group3
 */

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class ReportRowViewModel {

    private final StringProperty column1 = new SimpleStringProperty();
    private final StringProperty column2 = new SimpleStringProperty();
    private final StringProperty column3 = new SimpleStringProperty();

    public ReportRowViewModel() {
    }

    public ReportRowViewModel(String c1, String c2, String c3) {
        this.column1.set(c1);
        this.column2.set(c2);
        this.column3.set(c3);
    }

    public String getColumn1() {
        return column1.get();
    }

    public StringProperty column1Property() {
        return column1;
    }

    public String getColumn2() {
        return column2.get();
    }

    public StringProperty column2Property() {
        return column2;
    }

    public String getColumn3() {
        return column3.get();
    }

    public StringProperty column3Property() {
        return column3;
    }
}


