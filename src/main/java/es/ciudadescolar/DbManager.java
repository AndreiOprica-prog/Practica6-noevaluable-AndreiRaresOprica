package es.ciudadescolar;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.lang.reflect.Type;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.Properties;
import java.util.Scanner;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DbManager {
    
    private static final Logger LOG = LoggerFactory.getLogger(DbManager.class);
    private static final String DRIVER = "driver";
    private static final String URL = "url";
    private static final String USER = "user";
    private static final String PASSWORD = "password";

    private static Connection con = null;

    public DbManager() {

        Properties prop = new Properties();

        try {
            prop.load(new FileInputStream("conexionBD.properties"));
            Class.forName(prop.getProperty(DRIVER));
            con = DriverManager.getConnection(prop.getProperty(URL), prop.getProperty(USER), prop.getProperty(PASSWORD));
            LOG.debug("Establecida conexión satisfactoriamente");
        } catch (IOException e) {
            LOG.error("Imposible cargar propiedades de la conexión");
        } catch (ClassNotFoundException e) {
            LOG.error("Registro de driver con error: "+ e.getMessage());
        } catch (SQLException e) {
            LOG.error("Imposible establecer conexion con la BD: "+e.getMessage());
        }

    }

    public boolean cerrarBd()
    {
        boolean status = false;

        if (con != null)
        {
            try 
            {
                con.close();
                LOG.debug("Cerrada conexión satisfactoriamente");
                status = true;
            } 
            catch (SQLException e) 
            {
                LOG.error("Error cerrando la conexion: "+e.getMessage());
            }
        }
        return status;
    }

    public void guardarPelisNuevasEnFilm(File fichero) {

        PreparedStatement pstAltaPeli = null;
        PreparedStatement pstAltaFilm_Actor = null;
        PreparedStatement pstAltaActor = null;

        try {
            BufferedReader br = new BufferedReader(new FileReader(fichero));

            String linea;

            br.readLine();

            pstAltaPeli = con.prepareStatement(SQL.ALTA_NUEVA_PELI);
            pstAltaFilm_Actor = con.prepareStatement(SQL.ALTA_NUEVO_FILM_ACTOR);
            pstAltaActor = con.prepareStatement(SQL.ALTA_ACTOR);
            con.setAutoCommit(false); // desde aquí yo soy responsable de hacer el commit o el rollback

            while((linea = br.readLine()) != null) {

                String elementosDeLaPeli[] = linea.split("\\|");

                LOG.debug("LINEA LEIDA: " + linea);

                if (con != null) {
                    try {
                        pstAltaPeli.setInt(1, Integer.valueOf(elementosDeLaPeli[0]));
                        pstAltaPeli.setString(2, elementosDeLaPeli[1]);
                        pstAltaPeli.setInt(3, Integer.valueOf(elementosDeLaPeli[2]));
                        pstAltaPeli.setInt(4, Integer.valueOf(elementosDeLaPeli[3]));
                        pstAltaPeli.setInt(5, Integer.valueOf(elementosDeLaPeli[4]));
                        pstAltaPeli.setFloat(6, Float.valueOf(elementosDeLaPeli[5]));
                        pstAltaPeli.setFloat(7, Float.valueOf(elementosDeLaPeli[6]));
                        pstAltaPeli.setString(8, elementosDeLaPeli[7]);

                        pstAltaPeli.executeUpdate();
                        pstAltaPeli.clearParameters();  // como queremos reutilizar, nos aseguramos que se borren parámetros de iteración previa

                        String[] actores = elementosDeLaPeli[8].split(", ");

                        for (int i = 0; i < actores.length; i++) {
                            String[] separarElIDDelNombre = actores[i].split("-");

                            String[] separarElNombreDelApellido = separarElIDDelNombre[1].split(" ");

                            if (!existeActor(Integer.parseInt(separarElIDDelNombre[0]))) {
                                LOG.debug("Guardando actor...");

                                pstAltaActor.setInt(1, Integer.valueOf(separarElIDDelNombre[0]));
                                pstAltaActor.setString(2, separarElNombreDelApellido[0]);
                                pstAltaActor.setString(3, separarElNombreDelApellido[1]);

                                pstAltaActor.executeUpdate();
                                pstAltaActor.clearParameters();

                                LOG.debug("Guardando film_actor...");
                                pstAltaFilm_Actor.setInt(1, Integer.valueOf(separarElIDDelNombre[0]));
                                pstAltaFilm_Actor.setInt(2, Integer.valueOf(elementosDeLaPeli[0]));

                                pstAltaFilm_Actor.executeUpdate();
                                pstAltaFilm_Actor.clearParameters();

                                LOG.debug("Actor guardado correctamente");

                                LOG.debug("Film_actor guardado correctamente...");
                            }

                        }

                        con.commit();

                    } catch (SQLException e) {
                        LOG.error("Error durante el alta de peliculas de forma transaccional: "+e.getMessage());
                        try {
                            con.rollback();
                            LOG.debug("Rollback realizado correctamente");
                        } catch (SQLException e1) {
                            LOG.error("Error haciendo rollback de la transaccion: "+e.getMessage());
                        }
                    }

                }

            } 

            pstAltaPeli.close();
            pstAltaFilm_Actor.close();
            pstAltaActor.close();
            con.setAutoCommit(true); // restaurar autocommit para que bajo la misma sesión, cualquier alta, baja o modificación haga commit automáticamente
            LOG.debug("Liberación de recursos satisfactoria durante el alta transaccional");

            br.close();
            
        } catch (FileNotFoundException e) {
            LOG.error("Imposible la lectura del fichero de etxto: " + e.getMessage());
        } catch (IOException e) {
            e.printStackTrace();
        } catch (SQLException e2) {
            e2.printStackTrace();
        } finally {
                try {
                    if (pstAltaPeli != null) {
                        pstAltaPeli.close();
                    }

                    if (pstAltaFilm_Actor != null) {
                        pstAltaFilm_Actor.close();
                    }

                    if (pstAltaActor != null) {
                        pstAltaActor.close();
                    }
                } catch (SQLException e) {
                    LOG.error("Error al cerrar el PreparedStatement: " + e.getMessage());
                }
        }

    }

    public static void sueprarCantidad() {
        PreparedStatement pstSuperado = null;

        Scanner sc = new Scanner(System.in);

        LOG.debug("Introduzca la cantidad que quiera comprobar: ");

        int cantidad = sc.nextInt();

        if (con != null) {
            try {
                pstSuperado = con.prepareStatement(SQL.SUPERAR_CANTIDAD);

                pstSuperado.setInt(1, cantidad);

                ResultSet rstSuperado = pstSuperado.executeQuery();

                while(rstSuperado.next()) {
                    LOG.debug("El usuario con el id " + rstSuperado.getInt(1) + " ha superado el límite introducido de " + cantidad);
                }

                sc.close();
                pstSuperado.close();
            } catch (Exception e) {
                LOG.error("Error al abrir la consulta: " + e.getMessage());
            } finally {
                try {
                    if (pstSuperado != null) {
                        pstSuperado.close();
                    }
                } catch (SQLException e) {
                    LOG.error("Error al cerrar el PreparedStatement: " + e.getMessage());
                }
            }
        }

    }

    public static void recuperarStockSP() {
        CallableStatement cs = null;

        if (con != null) {
            try {
                cs = con.prepareCall(SQL.INVOCACION_SP_FILM_IN_STOCK);

                Scanner sc = new Scanner(System.in);
                LOG.debug("Introduzca el id de la película: ");
                int film_id = sc.nextInt();
                LOG.debug("Introduzca el id de la tienda: ");
                int store_id = sc.nextInt();

                cs.setInt(1, film_id);
                cs.setInt(2, store_id);
                cs.registerOutParameter(3, Types.INTEGER);

                cs.execute();

                int stockPeli = cs.getInt(3);

                LOG.debug("La película con id " + film_id + " tiene un stock de " + stockPeli + " en la tienda con id " + store_id);

                sc.close();

                cs.close();
            } catch (SQLException e) {
                LOG.error("Error al llamar al procedimiento almacenado: " + e.getMessage());
            } finally {
                try {
                    if (cs != null) {
                        cs.close();
                    }
                } catch (SQLException e) {
                    LOG.error("Error al cerrar el CallableStatement: " + e.getMessage());
                }
            }

        }
    }

    public static void funcionBalance() {
        CallableStatement cs = null;

        if (con != null) {
            try {
                cs = con.prepareCall(SQL.INVOCACION_FUNCION_BALANCE);

                Scanner sc = new Scanner(System.in);
                LOG.debug("Introduzca el id del cliente: ");
                int actor_id = sc.nextInt();
                sc.nextLine();
                LOG.debug("Introduce la fecha (YYYY-MM-DD): ");
                String fechaTexto = sc.nextLine();
                sc.nextLine();

                LocalDate fecha_cliente = null;

                try {
                    fecha_cliente = LocalDate.parse(fechaTexto);
                } catch (Exception e) {
                    LOG.error("La fecha que ha introducido no es válida: " + e.getMessage());
                }

                cs.registerOutParameter(1, Types.DECIMAL);
                cs.setInt(2, actor_id);
                cs.setDate(3, Date.valueOf(fecha_cliente));

                cs.execute();

                double balance = cs.getDouble(1);

                LOG.debug("El balance del cliente con id " + actor_id + " es " + balance);

                cs.close();
            } catch (SQLException e) {
                LOG.error("Error al llamar al procedimiento almacenado: " + e.getMessage());
            } finally {
                try {
                    if (cs != null) {
                        cs.close();
                    }
                } catch (SQLException e) {
                    LOG.error("Error al cerrar el CallableStatement: " + e.getMessage());
                }
            }

        }
    }

    public static void borrarClienteTransaccionalmente() {

        PreparedStatement pstEliminarPagosCliente = null;
        PreparedStatement pstEliminarAlquileresCliente = null;
        PreparedStatement pstEliminarCliente = null;
        PreparedStatement pstEliminarDireccionCliente = null;
        PreparedStatement pstGetTotalPagos = null;
        PreparedStatement pstGetTotalAlquileres = null;
        ResultSet rstPagos = null;
        ResultSet restAlquileres = null;

        if (con != null) {
            Scanner sc = new Scanner(System.in);
            LOG.debug("Introduzca el id del cliente que desea eliminar: ");
            int customer_id = sc.nextInt();
            sc.nextLine();

            if (!existeCliente(customer_id)) {
                LOG.warn("¡No hay ningún cliente cuyo ID sea el introducido por usted!");
            } else {
                try {
                    pstGetTotalPagos = con.prepareStatement(SQL.TOTAL_PAGOS_CLIENTE);
                    pstGetTotalAlquileres = con.prepareStatement(SQL.TOTAL_ALQUILERES_CLIENTE);
                    pstEliminarPagosCliente = con.prepareStatement(SQL.ELIMINAR_PAGOS_CLIENTE);
                    pstEliminarAlquileresCliente = con.prepareStatement(SQL.ELIMINAR_ALQUILERES_CLIENTE);
                    pstEliminarCliente = con.prepareStatement(SQL.ELIMINAR_CLIENTE);
                    pstEliminarDireccionCliente = con.prepareStatement(SQL.ELIMINAR_DIRECCION_CLIENTE);
                    con.setAutoCommit(false);

                    pstGetTotalPagos.setInt(1, customer_id);
                    pstGetTotalAlquileres.setInt(1, customer_id);
                    pstEliminarPagosCliente.setInt(1, customer_id);
                    pstEliminarAlquileresCliente.setInt(1, customer_id);
                    pstEliminarCliente.setInt(1, customer_id);
                    pstEliminarDireccionCliente.setInt(1, customer_id);

                    rstPagos = pstGetTotalPagos.executeQuery();
                    rstPagos.next();
                    int pagosBorrados = rstPagos.getInt(1);
                    LOG.debug("Se han borrado los " + pagosBorrados + " pagos del cliente que tenía el id " + customer_id);

                    restAlquileres = pstGetTotalAlquileres.executeQuery();
                    restAlquileres.next();
                    int alquileresBorrados = restAlquileres.getInt(1);
                    LOG.debug("Se han borrado los " + alquileresBorrados + " alquileres del cliente que tenía el id " + customer_id);

                    pstEliminarPagosCliente.executeUpdate();
                    pstEliminarPagosCliente.clearParameters();

                    pstEliminarAlquileresCliente.executeUpdate();
                    pstEliminarAlquileresCliente.clearParameters();

                    pstEliminarCliente.executeUpdate();
                    pstEliminarCliente.clearParameters();

                    pstEliminarDireccionCliente.executeUpdate();
                    pstEliminarDireccionCliente.clearParameters();

                    sc.close();
                    con.commit();
                    LOG.debug("Commit realizado correctamente.");
                    } catch (SQLException e) {
                        LOG.error("Error al realizar la consulta SQL: " + e.getMessage());
                        try {
                            con.rollback();
                            LOG.debug("Rollback realizado correctamente.");
                        } catch (SQLException e1) {
                            LOG.error("Error al realizar el rollabck: " + e.getMessage());
                        }
                }
            }

        }

    }

    public boolean existeActor(int actorId) {
        boolean existe = false;

        if (con != null) {
            try {
                PreparedStatement pst = con.prepareStatement(SQL.VER_SI_EXISTE_EL_ACTOR);

                pst.setInt(1, actorId);
                ResultSet rs = pst.executeQuery();

                if (rs.next()) {
                    existe = true;   // hay una fila → existe
                }
            } catch (SQLException e) {
                LOG.error("Error comprobando si existe el actor", e);
            }
        }

        return existe;
    }

    public static boolean existeCliente(int customer_id) {
        boolean existe = false;

        PreparedStatement pstExisteCliente = null;
        ResultSet rstExisteCliente = null;

        if (con != null) {
            try {
                pstExisteCliente = con.prepareStatement(SQL.EXISTE_CLIENTE);

                pstExisteCliente.setInt(1, customer_id);
                rstExisteCliente = pstExisteCliente.executeQuery();

                if (rstExisteCliente.next()) {
                    existe = true;
                }
            } catch (SQLException e) {
                LOG.error("Erro al realizar la sentencia que se dedica a comprobar si el cliente existe o no: " + e.getMessage());
            }
        }

        return existe;
    }

}
