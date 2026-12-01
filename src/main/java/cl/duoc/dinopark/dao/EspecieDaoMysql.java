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

    @Override
    public void guardarEspecies(List<EspecieDinosaurio> listaEspecies) throws Exception {
        String sql = "INSERT INTO especie_dinosaurio "
                + "(tipo, nombre_especie, periodo, peso, nivel_peligrosidad, tipo_planta_preferida) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection c = Conexion.conectar();
             PreparedStatement stmt = c.prepareStatement(sql)) {

            for (EspecieDinosaurio dino : listaEspecies) {
                asignarParametrosEspecie(stmt, dino);
                stmt.executeUpdate();
            }
        }
    }

    @Override
    public List<EspecieDinosaurio> cargarEspecies() throws Exception {
        List<EspecieDinosaurio> lista = new ArrayList<>();
        String sql = "SELECT id, tipo, nombre_especie, periodo, peso, "
                + "nivel_peligrosidad, tipo_planta_preferida "
                + "FROM especie_dinosaurio ORDER BY id ASC";

        try (Connection c = Conexion.conectar();
             PreparedStatement stmt = c.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                int id = rs.getInt("id");
                String tipo = rs.getString("tipo");
                String nombre = rs.getString("nombre_especie");
                String periodo = rs.getString("periodo");
                float peso = rs.getFloat("peso");

                EspecieDinosaurio dino;
                if ("Carnivoro".equalsIgnoreCase(tipo)) {
                    int peligrosidad = rs.getObject("nivel_peligrosidad") != null
                            ? rs.getInt("nivel_peligrosidad")
                            : 5;
                    dino = new EspecieCarnivoro(String.valueOf(id), nombre, periodo, peso, peligrosidad);
                } else {
                    String planta = rs.getString("tipo_planta_preferida");
                    if (planta == null || planta.trim().isEmpty()) {
                        planta = "Helechos";
                    }
                    dino = new EspecieHerbivoro(String.valueOf(id), nombre, periodo, peso, planta);
                }

                lista.add(dino);
            }
        }
        return lista;
    }

    @Override
    public void guardarEspecie(EspecieDinosaurio especie) throws SQLException {
        String sql = "INSERT INTO especie_dinosaurio "
                + "(tipo, nombre_especie, periodo, peso, nivel_peligrosidad, tipo_planta_preferida) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection c = Conexion.conectar();
             PreparedStatement stmt = c.prepareStatement(sql)) {

            asignarParametrosEspecie(stmt, especie);
            stmt.executeUpdate();
        }
    }

    @Override
    public void actualizarEspecie(EspecieDinosaurio especie) throws SQLException {

        try (Connection c = Conexion.conectar()){
            String sql = "UPDATE especie_dinosaurio "
                    + "SET tipo = ?, nombre_especie = ?, periodo = ?, peso = ?, "
                    + "nivel_peligrosidad = ?, tipo_planta_preferida = ? "
                    + "WHERE id = ?";
            PreparedStatement stmt = c.prepareStatement(sql);

            //asignarParametrosEspecie(stmt, especie);
            if (especie instanceof EspecieCarnivoro) {
                stmt.setString(1, "Carnivoro");
                stmt.setString(2, especie.getNombreEspecie());
                stmt.setString(3, especie.getPeriodo());
                stmt.setFloat(4, especie.getPeso());
                stmt.setInt(5, ((EspecieCarnivoro)especie).getNivelPeligrosidad());
                stmt.setNull(6, Types.VARCHAR);
            } else if (especie instanceof EspecieHerbivoro) {
                stmt.setString(1, "Herbivoro");
                stmt.setString(2, especie.getNombreEspecie());
                stmt.setString(3, especie.getPeriodo());
                stmt.setFloat(4, especie.getPeso());
                stmt.setNull(5, Types.INTEGER);
                stmt.setString(6, ((EspecieHerbivoro)especie).getTipoPlantaPreferida());
            }

            stmt.setInt(7, parsearId(especie.getId()));

            stmt.executeUpdate();
        }

    }

    @Override
    public void borrarEspecie(EspecieDinosaurio especie) throws SQLException {
        try (Connection c = Conexion.conectar()){

            String sql = "DELETE FROM especie_dinosaurio WHERE id = ?";
            PreparedStatement ps = c.prepareStatement(sql);

            ps.setInt(1, parsearId(especie.getId()));

            int filasAfectadas = ps.executeUpdate();

            c.close();
        }
    }

    /**
     * Asigna los 6 parámetros comunes y específicos (polimorfismo) al PreparedStatement.
     */
    private void asignarParametrosEspecie(PreparedStatement stmt, EspecieDinosaurio especie) throws SQLException {
        if (especie instanceof EspecieCarnivoro) {
            stmt.setString(1, "Carnivoro");
            stmt.setString(2, especie.getNombreEspecie());
            stmt.setString(3, especie.getPeriodo());
            stmt.setFloat(4, especie.getPeso());
            stmt.setInt(5, ((EspecieCarnivoro)especie).getNivelPeligrosidad());
            stmt.setNull(6, Types.VARCHAR);
        } else if (especie instanceof EspecieHerbivoro) {
            stmt.setString(1, "Herbivoro");
            stmt.setString(2, especie.getNombreEspecie());
            stmt.setString(3, especie.getPeriodo());
            stmt.setFloat(4, especie.getPeso());
            stmt.setNull(5, Types.INTEGER);
            stmt.setString(6, ((EspecieHerbivoro)especie).getTipoPlantaPreferida());
        } else {
            throw new SQLException("Tipo de especie no soportado: " + especie.getClass().getSimpleName());
        }
    }

    private int parsearId(String id) throws SQLException {
        if (id == null || id.trim().isEmpty()) {
            throw new SQLException("El ID de la especie es obligatorio para actualizar o eliminar.");
        }
        try {
            return Integer.parseInt(id.trim());
        } catch (NumberFormatException e) {
            throw new SQLException("El ID de la especie no es un número válido: " + id, e);
        }
    }
}