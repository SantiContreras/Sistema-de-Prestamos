package Config;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

public class TestConexionV2 {

    public static void main(String[] args) {

        try (Connection con = ConexionV2.obtenerConexion();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT DATABASE()")) {

            if (rs.next()) {
                System.out.println(
                    "CONEXION EXITOSA: " + rs.getString(1)
                );
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}