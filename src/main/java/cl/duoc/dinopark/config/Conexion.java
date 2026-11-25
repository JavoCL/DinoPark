package cl.duoc.dinopark.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Conexion {

    // Atributo estatico global y constante de la url de conexion
    private static final String URL = "jdbc:mysql://localhost:3306/dinopark_db";

    private static final String USUARIO = "root";
    private static final String CLAVE = "";

    public static Connection conectar() throws SQLException {
        return DriverManager.getConnection(URL, USUARIO, CLAVE);
    }
}