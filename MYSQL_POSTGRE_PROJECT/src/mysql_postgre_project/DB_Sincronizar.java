package mysql_postgre_project;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.swing.JOptionPane;
import java.util.*;
import java.io.*;

public class DB_Sincronizar {

    private static final String FILE_BORRADOS_MYSQL = "C:/Users/Usuario dell/OneDrive/Documentos/UNI2025/SEXTO SEMESTRE/BASES DE DATOS 1/PROYECTO 3/ARCHIVO.txt";
    private static final String FILE_BORRADOS_POSTGRES = "C:/Users/Usuario dell/OneDrive/Documentos/UNI2025/SEXTO SEMESTRE/BASES DE DATOS 1/PROYECTO 3/ARCHIVO2.txt";

    public static void sincronizar() {
        try (Connection mysqlConn = DB_CONEXION.getMySQLConn();
             Connection postgresConn = DB_CONEXION.getPostgresConn()) {

            // === 1. Leer DPI borrados desde archivos ===
            Set<String> borradosMySQL = leerDpisDesdeTxt(FILE_BORRADOS_MYSQL);
            Set<String> borradosPostgres = leerDpisDesdeTxt(FILE_BORRADOS_POSTGRES);

            // === 2. Eliminar registros según bitácora ===
            for (String dpi : borradosMySQL) eliminar(postgresConn, dpi);
            for (String dpi : borradosPostgres) eliminar(mysqlConn, dpi);

            // === 3. Cargar todos los registros actuales ===
            Map<String, Map<String, Object>> mysqlData = cargarDatos(mysqlConn);
            Map<String, Map<String, Object>> postgresData = cargarDatos(postgresConn);

            // === 4. Sincronización bidireccional ===
            Set<String> todosDpi = new HashSet<>();
            todosDpi.addAll(mysqlData.keySet());
            todosDpi.addAll(postgresData.keySet());

            for (String dpi : todosDpi) {
                if (borradosMySQL.contains(dpi) || borradosPostgres.contains(dpi)) continue;

                Map<String, Object> mysqlRow = mysqlData.get(dpi);
                Map<String, Object> postgresRow = postgresData.get(dpi);

                if (mysqlRow != null && postgresRow == null) {
                    insertar(postgresConn, mysqlRow); // Nuevo en MySQL → Postgres
                } else if (postgresRow != null && mysqlRow == null) {
                    insertar(mysqlConn, postgresRow); // Nuevo en Postgres → MySQL
                } else if (mysqlRow != null && postgresRow != null) {
                    java.sql.Timestamp mysqlTS = (java.sql.Timestamp) mysqlRow.get("ultimaModificacion");
                    java.sql.Timestamp pgTS = (java.sql.Timestamp) postgresRow.get("ultimaModificacion");

                    if (mysqlTS.after(pgTS)) {
                        actualizarSiEsNecesario(postgresConn, mysqlRow, postgresRow, "POSTGRES");
                    } else if (pgTS.after(mysqlTS)) {
                        actualizarSiEsNecesario(mysqlConn, postgresRow, mysqlRow, "MYSQL");
                    }
                }
            }

            // === 5. Limpiar archivos de borrados ===
            limpiarTxt(FILE_BORRADOS_MYSQL);
            limpiarTxt(FILE_BORRADOS_POSTGRES);

            JOptionPane.showMessageDialog(null, "✅ Sincronización bidireccional completada.");

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, "❌ Error en sincronización: " + e.getMessage());
        }
    }

    // Cargar todos los registros de la BD en un Map
    private static Map<String, Map<String, Object>> cargarDatos(Connection conn) throws SQLException {
        Map<String, Map<String, Object>> datos = new HashMap<>();
        String sql = "SELECT * FROM TRABAJADOR";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                datos.put(rs.getString("dpi"), rowToMap(rs));
            }
        }
        return datos;
    }

    // Convierte un ResultSet en Map
    private static Map<String, Object> rowToMap(ResultSet rs) throws SQLException {
        Map<String, Object> map = new HashMap<>();
        map.put("dpi", rs.getString("dpi"));
        map.put("primerNombre", rs.getString("primerNombre"));
        map.put("segundoNombre", rs.getString("segundoNombre"));
        map.put("primerApellido", rs.getString("primerApellido"));
        map.put("segundoApellido", rs.getString("segundoApellido"));
        map.put("direccion", rs.getString("direccion"));
        map.put("telefonoCasa", rs.getString("telefonoCasa"));
        map.put("telefonoMovil", rs.getString("telefonoMovil"));
        map.put("salarioBase", rs.getBigDecimal("salarioBase"));
        map.put("bonificacion", rs.getBigDecimal("bonificacion"));
        map.put("ultimaModificacion", rs.getTimestamp("ultimaModificacion"));
        return map;
    }

    // Insertar registro
    private static void insertar(Connection conn, Map<String, Object> row) throws SQLException {
        String sql = "INSERT INTO TRABAJADOR (dpi, primerNombre, segundoNombre, primerApellido, segundoApellido, direccion, telefonoCasa, telefonoMovil, salarioBase, bonificacion, ultimaModificacion) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, (String) row.get("dpi"));
            ps.setString(2, (String) row.get("primerNombre"));
            ps.setString(3, (String) row.get("segundoNombre"));
            ps.setString(4, (String) row.get("primerApellido"));
            ps.setString(5, (String) row.get("segundoApellido"));
            ps.setString(6, (String) row.get("direccion"));
            ps.setString(7, (String) row.get("telefonoCasa"));
            ps.setString(8, (String) row.get("telefonoMovil"));
            ps.setBigDecimal(9, (java.math.BigDecimal) row.get("salarioBase"));
            ps.setBigDecimal(10, (java.math.BigDecimal) row.get("bonificacion"));
            ps.setTimestamp(11, (java.sql.Timestamp) row.get("ultimaModificacion"));
            ps.executeUpdate();
        }
    }

    // Actualizar registro si fuente es más reciente
    private static void actualizarSiEsNecesario(Connection conn, Map<String, Object> fuente, Map<String, Object> destino, String destinoNombre) throws SQLException {
        java.sql.Timestamp fuenteTS = (java.sql.Timestamp) fuente.get("ultimaModificacion");
        java.sql.Timestamp destinoTS = (java.sql.Timestamp) destino.get("ultimaModificacion");

        if (destinoTS == null || (fuenteTS != null && fuenteTS.after(destinoTS))) {
            String sql = "UPDATE TRABAJADOR SET primerNombre=?, segundoNombre=?, primerApellido=?, segundoApellido=?, direccion=?, telefonoCasa=?, telefonoMovil=?, salarioBase=?, bonificacion=?, ultimaModificacion=? WHERE dpi=?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, (String) fuente.get("primerNombre"));
                ps.setString(2, (String) fuente.get("segundoNombre"));
                ps.setString(3, (String) fuente.get("primerApellido"));
                ps.setString(4, (String) fuente.get("segundoApellido"));
                ps.setString(5, (String) fuente.get("direccion"));
                ps.setString(6, (String) fuente.get("telefonoCasa"));
                ps.setString(7, (String) fuente.get("telefonoMovil"));
                ps.setBigDecimal(8, (java.math.BigDecimal) fuente.get("salarioBase"));
                ps.setBigDecimal(9, (java.math.BigDecimal) fuente.get("bonificacion"));
                ps.setTimestamp(10, fuenteTS); // conservar el timestamp de la fuente
                ps.setString(11, (String) fuente.get("dpi"));
                ps.executeUpdate();
                System.out.println("Registro actualizado en " + destinoNombre + ": " + fuente.get("dpi"));
            }
        }
    }

    // Eliminar registro por DPI
    private static void eliminar(Connection conn, String dpi) throws SQLException {
        String sql = "DELETE FROM TRABAJADOR WHERE dpi = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, dpi);
            int filas = ps.executeUpdate();
            if (filas > 0) System.out.println("Registro eliminado: " + dpi);
        }
    }

    // Leer DPIs desde txt
    private static Set<String> leerDpisDesdeTxt(String filePath) {
        Set<String> dpis = new HashSet<>();
        try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (!line.trim().isEmpty()) dpis.add(line.trim());
            }
        } catch (IOException e) {
            System.out.println("⚠ No se pudo leer " + filePath + ": " + e.getMessage());
        }
        return dpis;
    }

    // Limpiar archivo txt
    private static void limpiarTxt(String filePath) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(filePath))) {
            pw.print("");
        } catch (IOException e) {
            System.out.println("⚠ No se pudo limpiar " + filePath + ": " + e.getMessage());
        }
    }
}
