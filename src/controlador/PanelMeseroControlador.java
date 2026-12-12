package controlador;

import vista.Ventana;
import modelo.entidades.Factura;
import modelo.entidades.Pedido;
import modelo.entidades.Plato;
import modelo.estructuras.Cola;
import modelo.estructuras.Pila;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import javax.swing.JOptionPane;

public class PanelMeseroControlador {

    private Ventana vista;
    private ArrayList<Plato> listaPlatosDisponibles;
    private Map<Integer, ArrayList<Plato>> ordenesPorMesa;
    private Cola<Pedido> colaCocina;
    private Pila<Factura> historialFacturas;
    private int cantidadMesas;
    private boolean actualizandoVistaMesas;
    private ArrayList<Factura> registroFacturas; // historial completo (incluye revertidas)

    private static final DateTimeFormatter FORMATO_HORA =
            DateTimeFormatter.ofPattern("hh:mm:ss a", new Locale("es", "CO"));

    public PanelMeseroControlador(
            Ventana vista,
            ArrayList<Plato> listaPlatosDisponibles,
            Cola<Pedido> colaCocina,
            Pila<Factura> historialFacturas,
            int cantidadMesas) {
        this.vista = vista;
        this.listaPlatosDisponibles = listaPlatosDisponibles;
        this.ordenesPorMesa = new HashMap<>();
        this.colaCocina = colaCocina;
        this.historialFacturas = historialFacturas;
        this.cantidadMesas = cantidadMesas;
        this.actualizandoVistaMesas = false;
        this.registroFacturas = new ArrayList<>();

        for (int i = 1; i <= cantidadMesas; i++) {
            ordenesPorMesa.put(i, new ArrayList<>());
        }

        inicializarEventos();
        refrescarDesplegableMesas();
        refrescarPanelEstructuras();
    }

    private void inicializarEventos() {
        // Evento para añadir plato (+)
        vista.alAgregarPlato(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                agregarPlato();
            }
        });

        // Evento Quitar plato de la lista
        vista.alQuitarPedido(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int posicionEliminada = Integer.parseInt(e.getActionCommand());
                quitarPlato(posicionEliminada);
            }
        });

        // Evento al cambiar de mesa en el desplegable
        vista.alSeleccionarMesa(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!actualizandoVistaMesas) {
                    cargarOrdenDeMesaSeleccionada();
                }
            }
        });

        // Evento para reiniciar la mesa
        vista.alReiniciarMesa(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                reiniciarMesa();
            }
        });

        // Evento para generar factura y enviar pedido a cocina
        vista.alGenerarFactura(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                generarFactura();
            }
        });

        // Evento para revertir la última factura generada (LIFO)
        vista.alRevertirFactura(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                revertirFactura();
            }
        });
    }

    private int obtenerNumeroMesaActual() {
        int indice = vista.obtenerIndiceMesaSeleccionada();
        return (indice >= 0) ? indice + 1 : 1;
    }

    private ArrayList<Plato> obtenerOrdenMesaActual() {
        return ordenesPorMesa.get(obtenerNumeroMesaActual());
    }

    private void cargarOrdenDeMesaSeleccionada() {
        ArrayList<Plato> ordenActual = obtenerOrdenMesaActual();
        vista.limpiarPedidosMesero();

        if (ordenActual != null) {
            for (Plato plato : ordenActual) {
                vista.agregarPedidoMesero(plato.getNombre(), String.format("%.2f", plato.getPrecio()));
            }
        }
        recalcularTotal();
    }

    private void agregarPlato() {
        String nombreSeleccionado = vista.obtenerPlatoSeleccionado();

        if (nombreSeleccionado == null || nombreSeleccionado.equals("Escoja el plato")) {
            return;
        }

        Plato platoObj = buscarPlatoPorNombre(nombreSeleccionado);
        if (platoObj != null) {
            obtenerOrdenMesaActual().add(platoObj);
            vista.agregarPedidoMesero(platoObj.getNombre(), String.format("%.2f", platoObj.getPrecio()));
            recalcularTotal();
            refrescarDesplegableMesas();
        }
    }

    private void quitarPlato(int posicion) {
        ArrayList<Plato> ordenActual = obtenerOrdenMesaActual();
        if (posicion >= 0 && posicion < ordenActual.size()) {
            ordenActual.remove(posicion);
            recalcularTotal();
            refrescarDesplegableMesas();
        }
    }

    private void recalcularTotal() {
        double total = 0.0;
        for (Plato plato : obtenerOrdenMesaActual()) {
            total += plato.getPrecio();
        }
        vista.actualizarTotal(String.format("%.2f", total));
    }

    private void reiniciarMesa() {
        obtenerOrdenMesaActual().clear();
        vista.limpiarPedidosMesero();
        vista.actualizarTotal("0.00");
        refrescarDesplegableMesas();
    }

    private void generarFactura() {
        ArrayList<Plato> ordenActual = obtenerOrdenMesaActual();
        if (ordenActual.isEmpty()) {
            JOptionPane.showMessageDialog(vista, "Debe agregar al menos un plato para generar la factura.");
            return;
        }

        int numeroMesa = obtenerNumeroMesaActual();
        String mesaTexto = String.valueOf(numeroMesa);

        ArrayList<Pedido> ordenFactura = new ArrayList<>();
        double totalFactura = 0.0;

        for (Plato plato : ordenActual) {
            Pedido nuevoPedido = new Pedido();
            nuevoPedido.setNumeroMesa(numeroMesa);
            nuevoPedido.setPlato(plato);

            ordenFactura.add(nuevoPedido);
            totalFactura += plato.getPrecio();

            colaCocina.encolar(nuevoPedido);
            vista.agregarPedidoCocina(plato.getNombre(), mesaTexto);
        }

        Factura nuevaFactura = new Factura();
        nuevaFactura.setNumeroMesa(numeroMesa);
        nuevaFactura.setTotalPagado(totalFactura);
        nuevaFactura.setOrden(ordenFactura);
        nuevaFactura.setMesero(vista.obtenerMeseroSeleccionado());
        historialFacturas.push(nuevaFactura);
        registroFacturas.add(nuevaFactura);

        reiniciarMesa();
        refrescarPanelEstructuras();
    }

    private void revertirFactura() {
        if (historialFacturas.estaVacia()) {
            JOptionPane.showMessageDialog(vista, "No hay facturas recientes para revertir.");
            return;
        }

        Factura ultimaFactura = historialFacturas.pop();
        ultimaFactura.setRevertida(true);
        ArrayList<Pedido> pedidosFactura = ultimaFactura.getOrden();

        Cola<Pedido> colaAuxiliar = new Cola<>();
        int pedidosCanceladosCocina = 0;

        while (!colaCocina.estaVacia()) {
            Pedido actual = colaCocina.desencolar();
            if (pedidosFactura != null && pedidosFactura.contains(actual)) {
                pedidosCanceladosCocina++;
            } else {
                colaAuxiliar.encolar(actual);
            }
        }

        vista.limpiarPedidosCocina();
        while (!colaAuxiliar.estaVacia()) {
            Pedido restante = colaAuxiliar.desencolar();
            colaCocina.encolar(restante);
            vista.agregarPedidoCocina(
                restante.getPlato().getNombre(),
                String.valueOf(restante.getNumeroMesa())
            );
        }

        int mesaRevertida = ultimaFactura.getNumeroMesa();
        ArrayList<Plato> ordenMesaRevertida = ordenesPorMesa.get(mesaRevertida);
        ordenMesaRevertida.clear();

        if (pedidosFactura != null) {
            for (Pedido pedido : pedidosFactura) {
                if (pedido.getPlato() != null) {
                    ordenMesaRevertida.add(pedido.getPlato());
                }
            }
        }

        actualizandoVistaMesas = true;
        try {
            vista.seleccionarIndiceMesa(mesaRevertida - 1);
        } finally {
            actualizandoVistaMesas = false;
        }

        cargarOrdenDeMesaSeleccionada();
        refrescarDesplegableMesas();
        refrescarPanelEstructuras();

        JOptionPane.showMessageDialog(
            vista,
            "Factura de la Mesa " + mesaRevertida
                + " ($" + String.format("%.2f", ultimaFactura.getTotalPagado()) + ") revertida.\n"
                + "Pedidos retirados de cocina: " + pedidosCanceladosCocina
                + ". Puede modificar la orden o pulsar 'Reiniciar Mesa'."
        );
    }

    public void refrescarDesplegableMesas() {
        String[] opciones = new String[cantidadMesas];

        for (int i = 1; i <= cantidadMesas; i++) {
            int platosSinFacturar = ordenesPorMesa.get(i).size();
            int platosEnCocina = contarPedidosPendientesEnCocina(i);
            int totalPlatos = platosSinFacturar + platosEnCocina;

            if (totalPlatos == 0) {
                opciones[i - 1] = "Mesa " + i + " (Libre)";
            } else if (totalPlatos == 1) {
                opciones[i - 1] = "Mesa " + i + " (Ocupada - 1 plato)";
            } else {
                opciones[i - 1] = "Mesa " + i + " (Ocupada - " + totalPlatos + " platos)";
            }
        }

        actualizandoVistaMesas = true;
        try {
            vista.cargarMesas(opciones);
        } finally {
            actualizandoVistaMesas = false;
        }
    }

    /**
     * Envia a la vista el estado actual de la cola de cocina, la pila de facturas
     * y el historial. Solo lee las estructuras: no encola, desencola ni hace pop.
     */
    public void refrescarPanelEstructuras() {
        // ---- Cola (orden logico del frente al fin) ----
        int tamCola = colaCocina.getTamagno();
        String[] platosCola = new String[tamCola];
        String[] mesasCola = new String[tamCola];
        for (int i = 0; i < tamCola; i++) {
            Pedido p = colaCocina.obtenerEnPosicion(i);
            platosCola[i] = p.getPlato().getNombre();
            mesasCola[i] = String.valueOf(p.getNumeroMesa());
        }
        // Arreglo interno tal como esta en memoria
        int capCola = colaCocina.getCapacidad();
        String[] celdasCola = new String[capCola];
        String[] detallesCola = new String[capCola];
        for (int i = 0; i < capCola; i++) {
            Pedido p = colaCocina.getDato(i);
            if (p != null) {
                celdasCola[i] = "M" + p.getNumeroMesa();
                detallesCola[i] = p.getPlato().getNombre() + " (Mesa " + p.getNumeroMesa() + ")";
            }
        }
        vista.mostrarCola(platosCola, mesasCola, celdasCola, detallesCola,
                colaCocina.getIndiceFrente(), colaCocina.getIndiceFin());

        // ---- Pila (desde el tope hacia abajo) ----
        int tamPila = historialFacturas.getTamagno();
        String[] titulos = new String[tamPila];
        String[] detalles = new String[tamPila];
        String[] totales = new String[tamPila];
        for (int i = 0; i < tamPila; i++) {
            Factura f = historialFacturas.obtenerDesdeTope(i);
            int cantidadPlatos = (f.getOrden() == null) ? 0 : f.getOrden().size();
            titulos[i] = "Factura Mesa " + f.getNumeroMesa();
            detalles[i] = "Mesero: " + f.getMesero() + "  \u2022  " + cantidadPlatos
                    + (cantidadPlatos == 1 ? " plato" : " platos") + "  \u2022  " + f.getFechaHora().format(FORMATO_HORA);
            totales[i] = String.valueOf(f.getTotalPagado());
        }
        int capPila = historialFacturas.getCapacidad();
        String[] celdasPila = new String[capPila];
        String[] detallesPila = new String[capPila];
        for (int i = 0; i < capPila; i++) {
            Factura f = historialFacturas.getDato(i);
            if (f != null) {
                celdasPila[i] = "M" + f.getNumeroMesa();
                detallesPila[i] = "Factura Mesa " + f.getNumeroMesa() + " - $" + String.format("%.0f", f.getTotalPagado());
            }
        }
        vista.mostrarPila(titulos, detalles, totales, celdasPila, detallesPila,
                historialFacturas.getIndiceTope());

        // ---- Historial (mas reciente primero) ----
        String[][] filas = new String[registroFacturas.size()][];
        for (int i = 0; i < registroFacturas.size(); i++) {
            Factura f = registroFacturas.get(registroFacturas.size() - 1 - i);
            StringBuilder platos = new StringBuilder();
            if (f.getOrden() != null) {
                for (Pedido p : f.getOrden()) {
                    if (platos.length() > 0) {
                        platos.append(", ");
                    }
                    platos.append(p.getPlato().getNombre());
                }
            }
            filas[i] = new String[]{
                "Mesa " + f.getNumeroMesa(),
                f.getMesero(),
                platos.toString(),
                f.getFechaHora().format(FORMATO_HORA),
                String.valueOf(f.getTotalPagado()),
                f.isRevertida() ? "Revertida" : "Emitida"
            };
        }
        vista.mostrarHistorial(filas);
        vista.actualizarContadorFacturas(tamPila);
    }

    private int contarPedidosPendientesEnCocina(int numeroMesa) {
        int contador = 0;
        Cola<Pedido> colaAuxiliar = new Cola<>();

        while (!colaCocina.estaVacia()) {
            Pedido actual = colaCocina.desencolar();
            if (actual.getNumeroMesa() == numeroMesa) {
                contador++;
            }
            colaAuxiliar.encolar(actual);
        }

        while (!colaAuxiliar.estaVacia()) {
            colaCocina.encolar(colaAuxiliar.desencolar());
        }

        return contador;
    }

    private Plato buscarPlatoPorNombre(String nombrePlato) {
        for (Plato plato : listaPlatosDisponibles) {
            if (plato.getNombre().equalsIgnoreCase(nombrePlato)) {
                return plato;
            }
        }
        return null;
    }
}