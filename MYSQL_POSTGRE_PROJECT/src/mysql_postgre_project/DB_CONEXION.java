/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package mysql_postgre_project;

/*IMPORTANDO CLASES QUE NOS AYUDARAN A CONECTAR A LAS BASES DE DATOS.*/
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import javax.swing.JOptionPane;

public class DB_CONEXION {
    
    //DATOS PARA CONECTAR A LA MySQL DB
    private static final String MYSQL_USER = "root"; 
    private static final String MYSQL_PASSWORD = "123456789";
    private static final String MYSQL_URL = "jdbc:mysql://localhost:3306/MySQL_DB";
    
    //DATOS PARA CONECTAR A POSTGRES DB
    private static final String POSTGRES_USER = "postgres";
    private static final String POSTGRES_PASSWORD = "123456789";
    private static final String POSTGRES_URL = "jdbc:postgresql://localhost:5432/POSTGRES_DB";
    
    public static Connection getMySQLConn(){
        Connection conn = null; 
        try{
            conn = DriverManager.getConnection(MYSQL_URL, MYSQL_USER, MYSQL_PASSWORD);
            JOptionPane.showMessageDialog(null,"CONEXION EXITOSA A MySQL_DB");
        }catch(SQLException e){
            JOptionPane.showMessageDialog(null,"ERROR DE CONEXION A LA BASE DE DATOS" + e.getMessage());
            e.printStackTrace();
        }
        return conn; 
    }
    
    public static Connection getPostgresConn(){
        Connection conn = null; 
        try{
            conn = DriverManager.getConnection(POSTGRES_URL, POSTGRES_USER, POSTGRES_PASSWORD);
            JOptionPane.showMessageDialog(null,"CONEXION EXITOSA A POSTGRES_DB");
        }catch(SQLException e){
            JOptionPane.showMessageDialog(null,"ERROR DE CONEXION A LA BASE DE DATOS" + e.getMessage());
            e.printStackTrace();
        }
        return conn; 
    }
 
}
