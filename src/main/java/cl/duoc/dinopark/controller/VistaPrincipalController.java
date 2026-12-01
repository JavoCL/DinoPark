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
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.util.List;

/**
 * Controlador principal para la vista unificada de DinoPark-Dex.
 * Gestiona la TableView central y el formulario lateral para crear,
 * editar (cargar al formulario y actualizar) y eliminar especies en MariaDB.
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
    // 2: COMPONENTES FXML - FORMULARIO Y BOTONES

    @FXML private ComboBox<String> cbTipo;
    @FXML private TextField txtCodigo;
    @FXML private TextField txtNombreEspecie;
    @FXML private ComboBox<String> cbPeriodo;
    @FXML private TextField txtPeso;
    @FXML private ComboBox<Integer> cbPeligrosidad;
    @FXML private TextField txtPlantaPreferida;

    @FXML private Label lbPeligrosidad;
    @FXML private Label lbPlantaPreferida;

    @FXML private Button btnGuardarEspecie;
    @FXML private Button btnActualizarEspecie; // En el FXML tiene el texto "## Editar especie"
    @FXML private Button btnEliminarEspecie;
    @FXML private Button btnLimpiarFormulario;
    @FXML private Label lblMensaje;

    // -------------------------------------------------------------------------------------------
    // 3: ATRIBUTOS DE LÓGICA, PERSISTENCIA Y ESTADO DE EDICIÓN

    private ObservableList<EspecieDinosaurio> listaObservable;
    private GestorParque gestor;
    private EspecieDao especieDao;

    // Guarda el código (ID) de la especie que se está editando actualmente.
    // Si es null -> modo CREACIÓN (txtCodigo habilitado, Guardar ejecuta INSERT).
    // Si tiene valor -> modo EDICIÓN (txtCodigo bloqueado, Guardar ejecuta UPDATE).
    private String idEnEdicion = null;

    /**
     * Método inicializador que se ejecuta automáticamente al abrir la ventana.
     */
    @FXML
    public void initialize() {
        // -------------------------------------------------------------------------------------------
        // 4: CONFIGURACIÓN INICIAL DE LA TABLA, COMBOBOX Y CARGA DESDE BD

        gestor = GestorParque.getInstancia();
        especieDao = new EspecieDaoMysql();

        // Al iniciar en modo creación, el usuario sí puede escribir el código
        txtCodigo.setDisable(false);
        txtCodigo.setPromptText("Ej: DIN-C01");

        // Enlazar cada columna de la TableView con los atributos del modelo
        colTipo.setCellValueFactory(cellData -> {
            EspecieDinosaurio especie = cellData.getValue();
            String tipoStr = (especie instanceof EspecieCarnivoro) ? "Carnívoro" : "Herbívoro";
            return new SimpleStringProperty(tipoStr);
        });
        colCodigo.setCellValueFactory(new PropertyValueFactory<>("id"));
        colNombreEspecie.setCellValueFactory(new PropertyValueFactory<>("nombreEspecie"));
        colPeriodo.setCellValueFactory(new PropertyValueFactory<>("periodo"));
        colPeso.setCellValueFactory(new PropertyValueFactory<>("peso"));

        // Columna dinámica que muestra la característica propia según la subclase
        colCaracteristicas.setCellValueFactory(cellData -> {
            EspecieDinosaurio especie = cellData.getValue();
            String caracteristica = "";

            if (especie instanceof EspecieCarnivoro) {
                EspecieCarnivoro carnivoro = (EspecieCarnivoro) especie;
                caracteristica = "Peligrosidad: " + carnivoro.getNivelPeligrosidad();
            } else if (especie instanceof EspecieHerbivoro) {
                EspecieHerbivoro herbivoro = (EspecieHerbivoro) especie;
                caracteristica = "Planta: " + herbivoro.getTipoPlantaPreferida();
            }

            return new SimpleStringProperty(caracteristica);
        });

        // Cargar las opciones predefinidas en los ComboBox
        cbTipo.setItems(FXCollections.observableArrayList("Carnívoro", "Herbívoro"));
        cbPeriodo.setItems(FXCollections.observableArrayList("Triásico", "Jurásico", "Cretácico"));
        cbPeligrosidad.setItems(FXCollections.observableArrayList(1, 2, 3, 4, 5, 6, 7, 8, 9, 10));

        // Al iniciar, ocultamos los campos específicos hasta que el usuario elija un tipo
        actualizarCamposPorTipo(null);

        // Conectar la lista observable a la tabla visual
        listaObservable = FXCollections.observableArrayList();
        tblEspecies.setItems(listaObservable);

        // Cargar los registros existentes desde MariaDB al arrancar
        try {
            recargarTablaDesdeBD();
            mostrarMensajeInfo("Sistema listo. Ingrese una nueva especie o seleccione una y presione Editar.");
        } catch (Exception e) {
            mostrarMensajeError("No se pudieron cargar los datos desde MariaDB: " + e.getMessage());
        }
    }

    /**
     * Muestra u oculta los campos exclusivos según si el usuario elige Carnívoro o Herbívoro.
     */
    @FXML
    public void cambiarCategoria(ActionEvent event) {
        // -------------------------------------------------------------------------------------------
        // 5: CAMBIO DINÁMICO DE CAMPOS SEGÚN EL TIPO SELECCIONADO

        actualizarCamposPorTipo(cbTipo.getValue());
    }

    /**
     * Botón "++ Guardar especie" (onAction="#GuardarEspecie").
     * Sirve tanto para INSERTAR una especie nueva como para ACTUALIZAR una especie cargada en edición.
     */
    @FXML
    public void GuardarEspecie(ActionEvent event) {
        // -------------------------------------------------------------------------------------------
        // 6: GUARDAR ESPECIE (INSERTAR NUEVA O ACTUALIZAR EXISTENTE)

        try {
            // Caso 1: NO hay un código en edición -> creamos una especie nueva (INSERT)
            if (idEnEdicion == null) {
                // Tomamos el código ingresado por el usuario y validamos que no esté repetido
                String codigoIngresado = txtCodigo.getText();
                if (codigoIngresado == null || codigoIngresado.trim().isEmpty()) {
                    throw new DatoInvalidoException("Debe ingresar un código para la nueva especie.");
                }
                codigoIngresado = codigoIngresado.trim();

                if (existeCodigo(codigoIngresado)) {
                    throw new DatoInvalidoException("Ya existe una especie registrada con el código '" + codigoIngresado + "'.");
                }

                EspecieDinosaurio nuevaEspecie = construirEspecieDesdeFormulario(codigoIngresado);
                especieDao.guardarEspecie(nuevaEspecie);

                recargarTablaDesdeBD();
                limpiarFormulario();
                mostrarMensajeExito("¡Nueva especie (" + codigoIngresado + ") registrada correctamente en MariaDB!");

                // Caso 2: SÍ hay un código en edición -> actualizamos ese registro en la BD (UPDATE)
            } else {
                String codigoActualizado = idEnEdicion;
                EspecieDinosaurio especieActualizada = construirEspecieDesdeFormulario(codigoActualizado);
                especieDao.actualizarEspecie(especieActualizada);

                recargarTablaDesdeBD();
                limpiarFormulario();
                mostrarMensajeExito("¡Especie (" + codigoActualizado + ") actualizada correctamente en MariaDB!");
            }

        } catch (DatoInvalidoException e) {
            mostrarMensajeError("Validación: " + e.getMessage());
        } catch (Exception e) {
            mostrarMensajeError("Error al guardar en MariaDB: " + e.getMessage());
        }
    }

    /**
     * Botón "## Editar especie" (onAction="#ActualizarEspecie").
     * Toma la especie seleccionada en la tabla, carga sus datos en el formulario
     * y bloquea el campo Código para impedir que el ID sea modificado.
     */
    @FXML
    public void ActualizarEspecie(ActionEvent event) {
        // -------------------------------------------------------------------------------------------
        // 7: CARGAR ESPECIE SELECCIONADA AL FORMULARIO PARA EDITAR

        // 1. Verificar que el usuario haya seleccionado una fila en la tabla
        EspecieDinosaurio seleccionada = tblEspecies.getSelectionModel().getSelectedItem();
        if (seleccionada == null) {
            mostrarMensajeError("Validación: Debe seleccionar una especie de la tabla antes de presionar Editar.");
            return;
        }

        // 2. Guardar el código de la especie para activar el modo edición
        idEnEdicion = seleccionada.getId();

        // 3. Rellenar todos los campos del formulario con los datos actuales de la especie
        cargarEspecieEnFormulario(seleccionada);

        // 4. Bloquear el campo Código para que el usuario no pueda modificar la clave primaria
        txtCodigo.setDisable(true);

        // 5. Avisar al usuario cómo finalizar la actualización
        mostrarMensajeInfo("Editando especie '" + idEnEdicion + "'. Modifique los datos y presione 'Guardar especie'.");
    }

    /**
     * Botón "-- Eliminar especie" (onAction="#EliminarEspecie").
     * Elimina directamente de MariaDB la especie seleccionada en la tabla.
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

            // 3. Refrescar la tabla y limpiar el formulario (también vuelve a habilitar txtCodigo)
            recargarTablaDesdeBD();
            limpiarFormulario();

            // 4. Confirmar el borrado en la etiqueta de mensajes
            mostrarMensajeExito("¡Especie (" + seleccionada.getId() + ") eliminada correctamente!");

        } catch (DatoInvalidoException e) {
            mostrarMensajeError("Validación: " + e.getMessage());
        } catch (Exception e) {
            mostrarMensajeError("Error al eliminar en MariaDB: " + e.getMessage());
        }
    }

    /**
     * Botón "Limpiar formulario" (onAction="#LimpiarFormulario").
     * Vacía todos los campos, cancela el modo edición y vuelve a habilitar el campo Código.
     */
    @FXML
    public void LimpiarFormulario(ActionEvent event) {
        // -------------------------------------------------------------------------------------------
        // 9: ACCIÓN DEL BOTÓN LIMPIAR FORMULARIO

        limpiarFormulario();
        mostrarMensajeInfo("Formulario limpio. Listo para ingresar una nueva especie.");
    }

    // -------------------------------------------------------------------------------------------
    // 10: MÉTODOS AUXILIARES (VALIDACIÓN, CARGA AL FORMULARIO, REFRESCO Y MENSAJES)

    /**
     * Lee los campos del formulario, valida los datos y crea el objeto Carnívoro o Herbívoro
     * con el código String recibido.
     */
    private EspecieDinosaurio construirEspecieDesdeFormulario(String codigo) throws DatoInvalidoException {
        // 1. Validar código
        if (codigo == null || codigo.trim().isEmpty()) {
            throw new DatoInvalidoException("El código de la especie no puede estar vacío.");
        }

        // 2. Validar tipo de especie
        String tipo = cbTipo.getValue();
        if (tipo == null || tipo.isEmpty()) {
            throw new DatoInvalidoException("Debe seleccionar un tipo de especie (Carnívoro o Herbívoro).");
        }

        // 3. Validar nombre y período
        String nombreEspecie = txtNombreEspecie.getText();
        String periodo = cbPeriodo.getValue();
        if (nombreEspecie == null || nombreEspecie.trim().isEmpty() || periodo == null) {
            throw new DatoInvalidoException("El nombre de la especie y el período son obligatorios.");
        }

        // 4. Validar y convertir el peso a float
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

        // 5. Instanciar según el tipo elegido (polimorfismo) usando siempre el constructor con ID
        if ("Carnívoro".equals(tipo)) {
            Integer peligrosidad = cbPeligrosidad.getValue();
            if (peligrosidad == null) {
                throw new DatoInvalidoException("Debe seleccionar un nivel de peligrosidad para el carnívoro.");
            }
            return new EspecieCarnivoro(codigo.trim(), nombreEspecie.trim(), periodo, peso, peligrosidad);
        }

        if ("Herbívoro".equals(tipo)) {
            String plantaPreferida = txtPlantaPreferida.getText();
            if (plantaPreferida == null || plantaPreferida.trim().isEmpty()) {
                throw new DatoInvalidoException("Debe ingresar la planta preferida para el herbívoro.");
            }
            return new EspecieHerbivoro(codigo.trim(), nombreEspecie.trim(), periodo, peso, plantaPreferida.trim());
        }

        throw new DatoInvalidoException("Tipo de especie no válido.");
    }

    /**
     * Comprueba si ya existe una especie registrada con el mismo código (sin distinguir mayúsculas).
     */
    private boolean existeCodigo(String codigo) {
        for (EspecieDinosaurio especie : gestor.getListaEspecies()) {
            if (especie.getId() != null && especie.getId().equalsIgnoreCase(codigo)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Rellena los campos del formulario con los atributos de la especie recibida.
     */
    private void cargarEspecieEnFormulario(EspecieDinosaurio especie) {
        txtCodigo.setText(especie.getId());
        txtNombreEspecie.setText(especie.getNombreEspecie());
        cbPeriodo.setValue(especie.getPeriodo());
        txtPeso.setText(String.valueOf(especie.getPeso()));

        // Identificamos la subclase para mostrar y completar el campo específico correspondiente
        if (especie instanceof EspecieCarnivoro) {
            EspecieCarnivoro carnivoro = (EspecieCarnivoro) especie;
            cbTipo.setValue("Carnívoro");
            actualizarCamposPorTipo("Carnívoro");
            cbPeligrosidad.setValue(carnivoro.getNivelPeligrosidad());
            txtPlantaPreferida.clear();

        } else if (especie instanceof EspecieHerbivoro) {
            EspecieHerbivoro herbivoro = (EspecieHerbivoro) especie;
            cbTipo.setValue("Herbívoro");
            actualizarCamposPorTipo("Herbívoro");
            txtPlantaPreferida.setText(herbivoro.getTipoPlantaPreferida());
            cbPeligrosidad.setValue(null);
        }
    }

    /**
     * Controla qué controles específicos son visibles en la fila inferior del formulario.
     */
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

    /**
     * Consulta los registros actualizados desde MariaDB y sincroniza GestorParque y la tabla.
     */
    private void recargarTablaDesdeBD() throws Exception {
        List<EspecieDinosaurio> especiesBD = especieDao.cargarEspecies();
        gestor.getListaEspecies().clear();
        for (EspecieDinosaurio dino : especiesBD) {
            gestor.agregarEspecie(dino);
        }
        listaObservable.setAll(gestor.getListaEspecies());
    }

    /**
     * Restablece el formulario a su estado inicial, habilita el campo Código
     * y vuelve al modo "nuevo registro".
     */
    private void limpiarFormulario() {
        idEnEdicion = null; // Vuelve a modo creación (INSERT)
        txtCodigo.setDisable(false); // Vuelve a permitir escribir un código nuevo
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