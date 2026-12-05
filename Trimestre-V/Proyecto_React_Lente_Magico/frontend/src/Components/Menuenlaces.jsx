// Quita tildes y mayúsculas: "optometra" encuentra "Optómetra"
export const normalizar = (texto) =>
    String(texto ?? "").normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase();

// Todos los enlaces del menú, para poder buscarlos (la sección se muestra como pista).
// Si agregas una página nueva al menú, agrégala también aquí.
export const ENLACES = [
    { texto: "Inicio", to: "/", seccion: "" },

    { texto: "Autorizaciones", to: "/autorizaciones", seccion: "Administrador" },
    { texto: "Usuarios", to: "/usuarios", seccion: "Administrador" },
    { texto: "Log de Errores", to: "/log-errores", seccion: "Administrador" },

    { texto: "Consultar Cliente", to: "/caja/consultar-cliente", seccion: "Caja · Clientes" },
    { texto: "Registrar Cliente", to: "/caja/registrar-datos-cliente", seccion: "Caja · Clientes" },
    { texto: "Agendar Consulta", to: "/caja/agendar-consulta", seccion: "Caja · Clientes" },
    { texto: "Cantidad de Productos Vendidos", to: "/caja/cantidad-productos-vendidos", seccion: "Caja · Productos" },
    { texto: "Visualizar Productos Vendidos", to: "/caja/visualizar-producto-vendido", seccion: "Caja · Productos" },
    { texto: "Precio del Producto", to: "/caja/precio-cada-producto", seccion: "Caja · Productos" },
    { texto: "Registrar Servicio", to: "/caja/registrar-servicio", seccion: "Caja · Productos" },
    { texto: "Confirmar Venta", to: "/caja/confirmar-venta", seccion: "Caja · Ventas" },
    { texto: "Visualizar Venta", to: "/caja/visualizar-venta", seccion: "Caja · Ventas" },
    { texto: "Efectivo", to: "/caja/efectivo", seccion: "Caja · Formas de Pago" },
    { texto: "Tarjeta de Crédito", to: "/caja/tarjeta-credito", seccion: "Caja · Formas de Pago" },
    { texto: "Tarjeta Débito", to: "/caja/tarjeta-debito", seccion: "Caja · Formas de Pago" },
    { texto: "Plataformas", to: "/caja/plataformas", seccion: "Caja · Formas de Pago" },
    { texto: "Confirmación de Banco", to: "/caja/confirmacion-banco", seccion: "Caja · Formas de Pago" },

    { texto: "Proveedores", to: "/consultar-proveedores", seccion: "Compras" },
    { texto: "Categorias", to: "/categorias", seccion: "Compras" },
    { texto: "Registro de compras", to: "/registro-compras", seccion: "Compras" },

    { texto: "Consultar Producto", to: "/consultarProducto", seccion: "Bodega" },

    { texto: "Historia Clínica", to: "/optometra/historia-clinica", seccion: "Optómetra" },
    { texto: "Agregar Consulta", to: "/optometra/agregar-consulta", seccion: "Optómetra" },
    { texto: "Antecedentes", to: "/optometra/antecedentes", seccion: "Optómetra" },
    { texto: "Generar Fórmula", to: "/optometra/generar-formula", seccion: "Optómetra" },
];