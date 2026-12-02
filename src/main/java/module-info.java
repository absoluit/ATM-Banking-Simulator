module com.example.atmbankingsimulator {
    requires javafx.controls;
    requires java.sql;

    exports com.example.atmbankingsimulator;
    opens com.example.atmbankingsimulator.model to javafx.base;
}