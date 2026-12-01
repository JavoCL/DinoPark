package cl.duoc.dinopark.controller;

import cl.duoc.dinopark.GestorParque;
import cl.duoc.dinopark.dao.EspecieDao;
import cl.duoc.dinopark.dao.EspecieDaoMysql;
import cl.duoc.dinopark.model.DatoInvalidoException;
import cl.duoc.dinopark.model.EspecieCarnivoro;
import cl.duoc.dinopark.model.EspecieDinosaurio;
import cl.duoc.dinopark.model.EspecieHerbivoro;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.util.List;
import java.util.Optional;

/**
 * Controlador principal para la vista unificada de DinoPark-Dex.
 * Gestiona la TableView central y el formulario dinámico lateral para
 * crear, actualizar y eliminar especies (carnívoras y herbívoras) en MariaDB.
 */
public class VistaPrincipalController {

    // -------------------------------------------------------------------------------------------
    // 1: COMPONENTES FXML - TABLA Y COLUMNAS

    @FXML private TableView<EspecieDinosaurio> tblEspecies;
    @FXML private TableColumn<EspecieDinosaurio, String> colTipo;
    @FXML private TableColumn<EspecieDinosaurio, String> colCodigo;
    @FXML private TableColumn<EspecieDinosaurio, String> colNombreEspecie;
    @FXML private TableColumn<EspecieDinosaurio, String> colPeriodo;
    @FXML private TableColumn<EspecieDinosaurio, Float> colPeso;
    @FXML private TableColumn<EspecieDinosaurio, String> colCaracteristicas;

    // -------------------------------------------------------------------------------------------
    // 2: COMPONENTES FXML - FORMULARIO DINÁMICO

    @FXML private ComboBox<String> cbTipo;
    @FXML private TextField txtCodigo;
    @FXML private TextField txtNombreEspecie;
    @FXML private ComboBox<String> cbPeriodo;
    @FXML private TextField txtPeso;
    @FXML private ComboBox<Integer> cbPeligrosidad;
    @FXML private TextField txtPlantaPreferida;

    @FXML private Label lbPeligrosidad;
    @FXML private Label lbPlantaPreferida;
    @FXML private Button btnAgregarEspecie;
    @FXML private Button btnActualizarEspecie;
    @FXML private Button btnEliminarEspecie;
    @FXML private Label lblMensaje;

    // -------------------------------------------------------------------------------------------
    // 3: ATRIBUTOS DE LÓGICA Y GESTIÓN

    private ObservableList<EspecieDinosaurio> listaObservable;
    private GestorParque gestor;
    private EspecieDao especieDao;

    /**
     * Método inicializador que se ejecuta automáticamente al cargar el FXML.
     */
    @FXML
    public void initialize() {
        // -------------------------------------------------------------------------------------------
        // 4: CONFIGURACIÓN INICIAL DE LA TABLA Y DATOS

        gestor = GestorParque.getInstancia();
        especieDao = new EspecieDaoMysql();

        // El ID es autoincremental en la BD: solo se muestra como referencia al seleccionar una fila
        txtCodigo.setEditable(false);
        txtCodigo.setPromptText("Autogenerado");

        // Mapeo de columnas de la TableView
        colTipo.setCellValueFactory(cellData -> {
            EspecieDinosaurio especie = cellData.getValue();
            String tipoStr = (especie instanceof EspecieCarnivoro) ? "Carnívoro" : "Herbívoro";
            return new SimpleStringProperty(tipoStr);
        });
        colCodigo.setCellValueFactory(new PropertyValueFactory<>("id"));
        colNombreEspecie.setCellValueFactory(new PropertyValueFactory<>("nombreEspecie"));
        colPeriodo.setCellValueFactory(new PropertyValueFactory<>("periodo"));
        colPeso.setCellValueFactory(new PropertyValueFactory<>("peso"));

        colCaracteristicas.setCellValueFactory(cellData -> {
            EspecieDinosaurio especie = cellData.getValue();
            String caracteristica = "";
            if (especie instanceof EspecieCarnivoro) {
                caracteristica = "Peligrosidad: " + ((EspecieCarnivoro)especie).getNivelPeligrosidad();
            } else if (especie instanceof EspecieHerbivoro) {
                caracteristica = "Planta: " + ((EspecieHerbivoro)especie).getTipoPlantaPreferida();
            }
            return new SimpleStringProperty(caracteristica);
        });

        // Poblar ComboBox
        cbTipo.setItems(FXCollections.observableArrayList("Carnívoro", "Herbívoro"));
        cbPeriodo.setItems(FXCollections.observableArrayList("Triásico", "Jurásico", "Cretácico"));
        cbPeligrosidad.setItems(FXCollections.observableArrayList(1, 2, 3, 4, 5, 6, 7, 8, 9, 10));

        // Ocultar campos específicos inicialmente
        actualizarCamposPorTipo(null);

        // Inicializar lista observable y cargar datos desde MariaDB
        listaObservable = FXCollections.observableArrayList();
        tblEspecies.setItems(listaObservable);

        // Listener: al seleccionar una fila en la tabla, carga sus datos en el formulario
        tblEspecies.getSelectionModel().selectedItemProperty().addListener((obs, anterior, seleccionada) -> {
            if (seleccionada != null) {
                cargarEspecieEnFormulario(seleccionada);
            }
        });

        try {
            recargarTablaDesdeBD();
            mostrarMensajeInfo("Sistema listo. Ingrese datos o seleccione una especie de la tabla.");
        } catch (Exception e) {
            mostrarMensajeError("No se pudieron cargar los datos desde MariaDB: " + e.getMessage());
        }
    }

    /**
     * Alterna la visibilidad de los campos específicos del formulario según el tipo seleccionado.
     */
    @FXML
    public void cambiarCategoria(ActionEvent event) {
        // -------------------------------------------------------------------------------------------
        // 5: CAMBIO DINÁMICO DE CAMPOS (INTERFAZ)

        actualizarCamposPorTipo(cbTipo.getValue());
    }

    /**
     * Valida, instancia y registra una nueva especie en MariaDB.
     */
    @FXML
    public void AgregarEspecie(ActionEvent event) {
        // -------------------------------------------------------------------------------------------
        // 6: CREAR ESPECIE (INSERT)

        try {
            // Para registros nuevos el ID es null (lo genera AUTO_INCREMENT)
            EspecieDinosaurio nuevaEspecie = construirEspecieDesdeFormulario(null);

            especieDao.guardarEspecie(nuevaEspecie);
            recargarTablaDesdeBD();
            limpiarFormulario();

            mostrarMensajeExito("¡Especie registrada correctamente en MariaDB!");

        } catch (DatoInvalidoException e) {
            mostrarMensajeError("Validación: " + e.getMessage());
        } catch (Exception e) {
            mostrarMensajeError("Error al registrar en MariaDB: " + e.getMessage());
        }
    }

    /**
     * Valida y actualiza la especie seleccionada actualmente en la tabla.
     */
    @FXML
    public void ActualizarEspecie(ActionEvent event) {
        // -------------------------------------------------------------------------------------------
        // 7: ACTUALIZAR ESPECIE (UPDATE)

        try {
            EspecieDinosaurio seleccionada = tblEspecies.getSelectionModel().getSelectedItem();
            if (seleccionada == null) {
                throw new DatoInvalidoException("Debe seleccionar una especie de la tabla para actualizar.");
            }

            // Se conserva el ID del registro seleccionado
            EspecieDinosaurio especieActualizada = construirEspecieDesdeFormulario(seleccionada.getId());

            especieDao.actualizarEspecie(especieActualizada);
            recargarTablaDesdeBD();
            limpiarFormulario();

            mostrarMensajeExito("¡Especie (ID " + seleccionada.getId() + ") actualizada correctamente!");

        } catch (DatoInvalidoException e) {
            mostrarMensajeError("Validación: " + e.getMessage());
        } catch (Exception e) {
            mostrarMensajeError("Error al actualizar en MariaDB: " + e.getMessage());
        }
    }

    /**
     * Elimina de MariaDB la especie seleccionada en la tabla previa confirmación.
     */
    @FXML
    public void EliminarEspecie(ActionEvent event) {
        // -------------------------------------------------------------------------------------------
        // 8: ELIMINAR ESPECIE (DELETE)

        try {
            // 1. Obtener la fila seleccionada en la tabla
            EspecieDinosaurio seleccionada = tblEspecies.getSelectionModel().getSelectedItem();
            if (seleccionada == null) {
                throw new DatoInvalidoException("Debe seleccionar una especie de la tabla para eliminar.");
            }

            // 2. Eliminar el registro en la base de datos mediante el DAO
            especieDao.borrarEspecie(seleccionada);

            // 3. Refrescar la tabla y limpiar el formulario
            recargarTablaDesdeBD();
            limpiarFormulario();

            // 4. Mostrar confirmación en el mensaje de la ventana
            mostrarMensajeExito("¡Especie (ID " + seleccionada.getId() + ") eliminada correctamente!");

        } catch (DatoInvalidoException e) {
            mostrarMensajeError("Validación: " + e.getMessage());
        } catch (Exception e) {
            mostrarMensajeError("Error al eliminar en MariaDB: " + e.getMessage());
        }
    }

    // -------------------------------------------------------------------------------------------
    // 9: MÉTODOS AUXILIARES

    private EspecieDinosaurio construirEspecieDesdeFormulario(String idExistente) throws DatoInvalidoException {
        String tipo = cbTipo.getValue();
        if (tipo == null || tipo.isEmpty()) {
            throw new DatoInvalidoException("Debe seleccionar un tipo de especie (Carnívoro o Herbívoro).");
        }

        String nombreEspecie = txtNombreEspecie.getText();
        String periodo = cbPeriodo.getValue();
        if (nombreEspecie == null || nombreEspecie.trim().isEmpty() || periodo == null) {
            throw new DatoInvalidoException("El nombre de la especie y el período son obligatorios.");
        }

        String pesoStr = txtPeso.getText();
        if (pesoStr == null || pesoStr.trim().isEmpty()) {
            throw new DatoInvalidoException("El campo peso no puede estar vacío.");
        }

        float peso;
        try {
            peso = Float.parseFloat(pesoStr.trim().replace(",", "."));
            if (peso <= 0) {
                throw new DatoInvalidoException("El peso debe ser un valor numérico mayor a 0.");
            }
        } catch (NumberFormatException e) {
            throw new DatoInvalidoException("El peso ingresado tiene un formato inválido (debe ser un número).");
        }

        if ("Carnívoro".equals(tipo)) {
            Integer peligrosidad = cbPeligrosidad.getValue();
            if (peligrosidad == null) {
                throw new DatoInvalidoException("Debe seleccionar un nivel de peligrosidad para el carnívoro.");
            }
            return (idExistente == null)
                    ? new EspecieCarnivoro(nombreEspecie.trim(), periodo, peso, peligrosidad)
                    : new EspecieCarnivoro(idExistente, nombreEspecie.trim(), periodo, peso, peligrosidad);
        }

        if ("Herbívoro".equals(tipo)) {
            String plantaPreferida = txtPlantaPreferida.getText();
            if (plantaPreferida == null || plantaPreferida.trim().isEmpty()) {
                throw new DatoInvalidoException("Debe ingresar la planta preferida para el herbívoro.");
            }
            return (idExistente == null)
                    ? new EspecieHerbivoro(nombreEspecie.trim(), periodo, peso, plantaPreferida.trim())
                    : new EspecieHerbivoro(idExistente, nombreEspecie.trim(), periodo, peso, plantaPreferida.trim());
        }

        throw new DatoInvalidoException("Tipo de especie no válido.");
    }

    private void cargarEspecieEnFormulario(EspecieDinosaurio especie) {
        txtCodigo.setText(especie.getId());
        txtNombreEspecie.setText(especie.getNombreEspecie());
        cbPeriodo.setValue(especie.getPeriodo());
        txtPeso.setText(String.valueOf(especie.getPeso()));

        if (especie instanceof EspecieCarnivoro) {
            cbTipo.setValue("Carnívoro");
            actualizarCamposPorTipo("Carnívoro");
            cbPeligrosidad.setValue(((EspecieCarnivoro)especie).getNivelPeligrosidad());
            txtPlantaPreferida.clear();
        } else if (especie instanceof EspecieHerbivoro) {
            cbTipo.setValue("Herbívoro");
            actualizarCamposPorTipo("Herbívoro");
            txtPlantaPreferida.setText(((EspecieHerbivoro)especie).getTipoPlantaPreferida());
            cbPeligrosidad.setValue(null);
        }

        mostrarMensajeInfo("Editando especie ID " + especie.getId() + ". Modifique los campos y presione Actualizar.");
    }

    private void actualizarCamposPorTipo(String seleccion) {
        boolean esCarnivoro = "Carnívoro".equals(seleccion);
        boolean esHerbivoro = "Herbívoro".equals(seleccion);

        cbPeligrosidad.setManaged(esCarnivoro);
        cbPeligrosidad.setVisible(esCarnivoro);
        lbPeligrosidad.setManaged(esCarnivoro);
        lbPeligrosidad.setVisible(esCarnivoro);

        txtPlantaPreferida.setManaged(esHerbivoro);
        txtPlantaPreferida.setVisible(esHerbivoro);
        lbPlantaPreferida.setManaged(esHerbivoro);
        lbPlantaPreferida.setVisible(esHerbivoro);
    }

    private void recargarTablaDesdeBD() throws Exception {
        List<EspecieDinosaurio> especiesBD = especieDao.cargarEspecies();
        gestor.getListaEspecies().clear();
        for (EspecieDinosaurio dino : especiesBD) {
            gestor.agregarEspecie(dino);
        }
        listaObservable.setAll(gestor.getListaEspecies());
    }

    private void limpiarFormulario() {
        tblEspecies.getSelectionModel().clearSelection();
        cbTipo.setValue(null);
        txtCodigo.clear();
        txtNombreEspecie.clear();
        cbPeriodo.setValue(null);
        txtPeso.clear();
        cbPeligrosidad.setValue(null);
        txtPlantaPreferida.clear();
        actualizarCamposPorTipo(null);
    }

    private void mostrarMensajeExito(String mensaje) {
        lblMensaje.setStyle("-fx-text-fill: #27ae60;");
        lblMensaje.setText(mensaje);
    }

    private void mostrarMensajeError(String mensaje) {
        lblMensaje.setStyle("-fx-text-fill: #c0392b;");
        lblMensaje.setText(mensaje);
    }

    private void mostrarMensajeInfo(String mensaje) {
        lblMensaje.setStyle("-fx-text-fill: #34495e;");
        lblMensaje.setText(mensaje);
    }
}