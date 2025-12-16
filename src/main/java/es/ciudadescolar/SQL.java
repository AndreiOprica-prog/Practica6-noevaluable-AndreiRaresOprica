package es.ciudadescolar;

public class SQL 
{

    protected static final String ALTA_NUEVA_PELI = "INSERT INTO film(film_id, title, release_year, language_id, rental_duration, rental_rate, replacement_cost, rating) VALUES (?,?,?,?,?,?,?,?)";

    protected static final String ALTA_ACTOR = "INSERT INTO actor(actor_id, first_name, last_name) VALUES (?,?,?)";

    protected static final String ALTA_NUEVO_FILM_ACTOR = "INSERT INTO film_actor(actor_id, film_id) VALUES (?,?)";

    protected static final String VER_SI_EXISTE_EL_ACTOR = "SELECT 1 FROM actor WHERE actor_id = ?";

    protected static final String SUPERAR_CANTIDAD = "SELECT c.customer_id AS 'cust_id', c.first_name AS 'nombre', c.last_name AS 'apellido', SUM(p.amount) AS 'importe total' FROM payment p, customer c WHERE p.customer_id = c.customer_id GROUP BY p.customer_id HAVING SUM(p.amount) > ?;";

    protected static final String INVOCACION_SP_FILM_IN_STOCK = "{CALL film_in_stock(?, ?, ?)}";

    protected static final String INVOCACION_FUNCION_BALANCE = "{? = CALL get_customer_balance(?, ?)};";



    //Sentencias SQL que permite el borrado en orden de los registros en diferentes tablas sobre un mismo cliente

    protected static final String EXISTE_CLIENTE = "SELECT * FROM customer WHERE customer_id = ?";

    protected static final String ELIMINAR_PAGOS_CLIENTE = "DELETE FROM payment WHERE customer_id = ?";
    
    protected static final String ELIMINAR_ALQUILERES_CLIENTE = "DELETE FROM rental WHERE customer_id = ?";

    protected static final String ELIMINAR_CLIENTE = "DELETE FROM customer WHERE customer_id = ?";

    protected static final String ELIMINAR_DIRECCION_CLIENTE = "DELETE FROM address WHERE address_id = (SELECT address_id FROM customer WHERE customer_id = ?)";

    protected static final String TOTAL_PAGOS_CLIENTE = "SELECT COUNT(payment_id) FROM payment WHERE customer_id = ?;";

    protected static final String TOTAL_ALQUILERES_CLIENTE = "SELECT COUNT(rental_id) FROM payment WHERE customer_id = ?;";

}
