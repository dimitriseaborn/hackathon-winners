module com.example.brillo {
    requires com.fasterxml.jackson.annotation;
    requires com.fasterxml.jackson.databind;
    requires com.fasterxml.jackson.datatype.jsr310;
    requires javafx.controls;
    requires javafx.fxml;
    requires playwright;
    requires java.net.http;
    requires java.desktop;
    requires java.logging;


    opens com.example.brillo to javafx.fxml;
    exports com.example.brillo;
    exports com.example.brillo.domaine;
    exports com.example.brillo.brioAPI;
    opens com.example.brillo.brioAPI to javafx.fxml, com.fasterxml.jackson.databind;
    exports com.example.brillo.brioAPI.dto;
    opens com.example.brillo.brioAPI.dto to com.fasterxml.jackson.databind, javafx.fxml;
}