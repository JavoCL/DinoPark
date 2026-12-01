package cl.duoc.dinopark.dao;

import cl.duoc.dinopark.config.Conexion;
import cl.duoc.dinopark.model.EspecieCarnivoro;
import cl.duoc.dinopark.model.EspecieDinosaurio;
import cl.duoc.dinopark.model.EspecieHerbivoro;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class EspecieDaoMysql implements EspecieDao {

    // -------------------------------------------------------------------------------------------
    // 1: GUARDAR LISTA COMPLETA (INSERT MÚLTIPLE)

    @Override
    public void guardarEspecies(List<EspecieDinosaurio> listaEspecies) throws Exception {

        try (Connection c = Conexion.conectar()){
            String sql = "INSERT INTO especie_dinosaurio "
                    + "(id, tipo, nombre_especie, periodo, peso, nivel_peligrosidad, tipo_planta_preferida) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?)";
            PreparedStatement stmt = c.prepareStatement(sql);

            for (EspecieDinosaurio especie : listaEspecies) {
                stmt.setString(1, especie.getId());

                if (especie instanceof EspecieCarnivoro) {
                    stmt.setString(2, "Carnivoro");
                    stmt.setString(3, especie.getNombreEspecie());
                    stmt.setString(4, especie.getPeriodo());
                    stmt.setFloat(5, especie.getPeso());
                    stmt.setInt(6, ((EspecieCarnivoro) especie).getNivelPeligrosidad());
                    stmt.setNull(7, Types.VARCHAR);
                } else if (especie instanceof EspecieHerbivoro) {
                    stmt.setString(2, "Herbivoro");
                    stmt.setString(3, especie.getNombreEspecie());
                    stmt.setString(4, especie.getPeriodo());
                    stmt.setFloat(5, especie.getPeso());
                    stmt.setNull(6, Types.INTEGER);
                    stmt.setString(7, ((EspecieHerbivoro) especie).getTipoPlantaPreferida());
                }

                stmt.executeUpdate();
            }

            c.close();
        }
    }

    // -------------------------------------------------------------------------------------------
    // 2: CARGAR TODAS LAS ESPECIES (SELECT)

    @Override
    public List<EspecieDinosaurio> cargarEspecies() throws Exception {
        List<EspecieDinosaurio> lista = new ArrayList<>();

        try (Connection c = Conexion.conectar()){

            String sql = "SELECT id, tipo, nombre_especie, periodo, peso, "
                    + "nivel_peligrosidad, tipo_planta_preferida "
                    + "FROM especie_dinosaurio ORDER BY id ASC";

            PreparedStatement stmt = c.prepareStatement(sql);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                // Ahora recuperamos el ID directamente como texto (VARCHAR)
                String id = rs.getString("id");
                String tipo = rs.getString("tipo");
                String nombre = rs.getString("nombre_especie");
                String periodo = rs.getString("periodo");
                float peso = rs.getFloat("peso");

                EspecieDinosaurio dino;

                if ("Carnivoro".equalsIgnoreCase(tipo)) {
                    int peligrosidad = rs.getObject("nivel_peligrosidad") != null
                            ? rs.getInt("nivel_peligrosidad")
                            : 5;
                    dino = new EspecieCarnivoro(id, nombre, periodo, peso, peligrosidad);
                } else {
                    String planta = rs.getString("tipo_planta_preferida");
                    if (planta == null || planta.trim().isEmpty()) {
                        planta = "Helechos";
                    }
                    dino = new EspecieHerbivoro(id, nombre, periodo, peso, planta);
                }

                lista.add(dino);
            }

            c.close();
        }
        return lista;
    }

    // -------------------------------------------------------------------------------------------
    // 3: GUARDAR UNA ESPECIE (INSERT INDIVIDUAL)

    @Override
    public void guardarEspecie(EspecieDinosaurio especie) throws SQLException {


        try (Connection c = Conexion.conectar()){

            String sql = "INSERT INTO especie_dinosaurio "
                    + "(id, tipo, nombre_especie, periodo, peso, nivel_peligrosidad, tipo_planta_preferida) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?)";
            PreparedStatement stmt = c.prepareStatement(sql);

            // Parámetro 1: el código String definido por el usuario
            stmt.setString(1, especie.getId());

            if (especie instanceof EspecieCarnivoro) {
                stmt.setString(2, "Carnivoro");
                stmt.setString(3, especie.getNombreEspecie());
                stmt.setString(4, especie.getPeriodo());
                stmt.setFloat(5, especie.getPeso());
                stmt.setInt(6, ((EspecieCarnivoro) especie).getNivelPeligrosidad());
                stmt.setNull(7, Types.VARCHAR);
            } else if (especie instanceof EspecieHerbivoro) {
                stmt.setString(2, "Herbivoro");
                stmt.setString(3, especie.getNombreEspecie());
                stmt.setString(4, especie.getPeriodo());
                stmt.setFloat(5, especie.getPeso());
                stmt.setNull(6, Types.INTEGER);
                stmt.setString(7, ((EspecieHerbivoro) especie).getTipoPlantaPreferida());
            }

            stmt.executeUpdate();

            c.close();
        }
    }

    // -------------------------------------------------------------------------------------------
    // 4: ACTUALIZAR UNA ESPECIE EXISTENTE (UPDATE)

    @Override
    public void actualizarEspecie(EspecieDinosaurio especie) throws SQLException {

        try (Connection c = Conexion.conectar()){
            String sql = "UPDATE especie_dinosaurio "
                    + "SET tipo = ?, nombre_especie = ?, periodo = ?, peso = ?, "
                    + "nivel_peligrosidad = ?, tipo_planta_preferida = ? "
                    + "WHERE id = ?";
            PreparedStatement stmt = c.prepareStatement(sql);

            if (especie instanceof EspecieCarnivoro) {
                stmt.setString(1, "Carnivoro");
                stmt.setString(2, especie.getNombreEspecie());
                stmt.setString(3, especie.getPeriodo());
                stmt.setFloat(4, especie.getPeso());
                stmt.setInt(5, ((EspecieCarnivoro) especie).getNivelPeligrosidad());
                stmt.setNull(6, Types.VARCHAR);
            } else if (especie instanceof EspecieHerbivoro) {
                stmt.setString(1, "Herbivoro");
                stmt.setString(2, especie.getNombreEspecie());
                stmt.setString(3, especie.getPeriodo());
                stmt.setFloat(4, especie.getPeso());
                stmt.setNull(5, Types.INTEGER);
                stmt.setString(6, ((EspecieHerbivoro) especie).getTipoPlantaPreferida());
            }

            // Parámetro 7: clave primaria String para ubicar el registro a actualizar
            stmt.setString(7, especie.getId());

            stmt.executeUpdate();

            c.close();
        }
    }

    // -------------------------------------------------------------------------------------------
    // 5: BORRAR UNA ESPECIE (DELETE)

    @Override
    public void borrarEspecie(EspecieDinosaurio especie) throws SQLException {

        try (Connection c = Conexion.conectar()){
            String sql = "DELETE FROM especie_dinosaurio WHERE id = ?";
            PreparedStatement stmt = c.prepareStatement(sql);

            stmt.setString(1, especie.getId());
            stmt.executeUpdate();

            c.close();
        }
    }
}