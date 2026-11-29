module com.example.brillo {
    requires javafx.controls;
    requires javafx.fxml;


    opens com.example.brillo to javafx.fxml;
    exports com.example.brillo;
}