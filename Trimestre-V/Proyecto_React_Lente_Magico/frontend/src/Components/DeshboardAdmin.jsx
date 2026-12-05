import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import "../Styles/DeshboardAdmin.css";
import { leerUsuario, modulosDe, ORDEN_MODULOS } from "../auth/roles";

const URL_USUARIOS = "/api/administrador/usuarios";
const URL_AUTORIZACIONES = "/api/administrador/autorizaciones";
const URL_LOG_ERRORES = "/api/administrador/logErrores";

// ---------------------------------------------------------------
// Textos de bienvenida de cada módulo
// ---------------------------------------------------------------
const TEXTOS = {
  administrador: {
    titulo: "Módulo de Administrador",
    subtitulo: "Gestiona accesos, roles de usuario y registros del sistema.",
  },
  optometra: {
    titulo: "Módulo de Optómetra",
    subtitulo: "Gestiona historias clínicas, consultas, antecedentes y fórmulas.",
  },
  caja: {
    titulo: "Módulo de Caja",
    subtitulo: "Gestiona clientes, ventas y pagos.",
  },
  compras: {
    titulo: "Módulo de Compras",
    subtitulo: "Gestiona proveedores, categorías y registros de compra.",
  },
  bodega: {
    titulo: "Módulo de Bodega",
    subtitulo: "Consulta productos e inventario disponible.",
  },
};

// ---------------------------------------------------------------
// Acciones rápidas de cada módulo (lo que ve un usuario de ese rol)
// ---------------------------------------------------------------
const ACCIONES = {
  administrador: [
    { to: "/usuarios", icono: "👤", color: "icon-blue", titulo: "Gestionar usuarios", desc: "Crear, editar o desactivar cuentas de acceso." },
    { to: "/autorizaciones", icono: "🔐", color: "icon-purple", titulo: "Configurar roles", desc: "Administrar permisos y autorizaciones." },
    { to: "/log-errores", icono: "⚠️", color: "icon-red", titulo: "Log de errores", desc: "Consultar fallos y registros del sistema." },
  ],
  optometra: [
    { to: "/optometra/historia-clinica", icono: "📋", color: "icon-blue", titulo: "Historia clínica", desc: "Consultar el historial de cada paciente." },
    { to: "/optometra/agregar-consulta", icono: "🩺", color: "icon-green", titulo: "Agregar consulta", desc: "Registrar una nueva valoración para un paciente." },
    { to: "/optometra/antecedentes", icono: "📝", color: "icon-orange", titulo: "Antecedentes", desc: "Registrar antecedentes médicos del paciente." },
    { to: "/optometra/generar-formula", icono: "👓", color: "icon-pink", titulo: "Generar fórmula", desc: "Crear la fórmula óptica de una consulta." },
  ],
  caja: [
    { to: "/caja/consultar-cliente", icono: "🔎", color: "icon-blue", titulo: "Consultar cliente", desc: "Buscar clientes registrados." },
    { to: "/caja/registrar-datos-cliente", icono: "🧾", color: "icon-green", titulo: "Registrar cliente", desc: "Agregar un nuevo cliente al sistema." },
    { to: "/caja/agendar-consulta", icono: "📅", color: "icon-purple", titulo: "Agendar consulta", desc: "Programar la cita de un cliente." },
    { to: "/caja/registrar-servicio", icono: "🛒", color: "icon-orange", titulo: "Registrar servicio", desc: "Agregar productos y servicios a la venta." },
    { to: "/caja/confirmar-venta", icono: "✅", color: "icon-teal", titulo: "Confirmar venta", desc: "Finalizar y confirmar una venta." },
    { to: "/caja/visualizar-venta", icono: "📄", color: "icon-pink", titulo: "Visualizar venta", desc: "Consultar el historial de ventas." },
    { to: "/caja/formas-pago", icono: "💵", color: "icon-green", titulo: "Formas de pago", desc: "Efectivo, tarjetas y plataformas." },
  ],
  compras: [
    { to: "/consultar-proveedores", icono: "🚚", color: "icon-orange", titulo: "Proveedores", desc: "Gestionar los proveedores." },
    { to: "/categorias", icono: "🏷️", color: "icon-purple", titulo: "Categorías", desc: "Administrar las categorías de productos." },
    { to: "/registro-compras", icono: "📦", color: "icon-blue", titulo: "Registro de compras", desc: "Registrar y consultar compras." },
  ],
  bodega: [
    { to: "/ConsultarProducto", icono: "🏬", color: "icon-teal", titulo: "Consultar producto", desc: "Consultar productos e inventario disponible." },
  ],
};

// Tarjetas de resumen que ve el administrador (un acceso a cada módulo)
const RESUMEN_ADMIN = [
  { to: "/caja/consultar-cliente", icono: "💵", color: "icon-green", titulo: "Caja", desc: "Gestionar clientes, ventas y pagos." },
  { to: "/consultar-proveedores", icono: "📦", color: "icon-orange", titulo: "Compras", desc: "Gestionar proveedores, categorías y registros de compra." },
  { to: "/ConsultarProducto", icono: "🏬", color: "icon-teal", titulo: "Bodega", desc: "Consultar productos e inventario disponible." },
  { to: "/optometra/agregar-consulta", icono: "👓", color: "icon-pink", titulo: "Optómetra", desc: "Consultas, historia clínica y fórmulas ópticas." },
];

// Servidor Node (el mismo que usa el login)
const API_URL = "http://localhost:5000/api";

// ---------------------------------------------------------------
// Tabla inferior de cada módulo (lo "reciente" de su trabajo).
// El administrador mantiene su tabla de últimos usuarios.
// Para cambiar el endpoint o las columnas de un módulo, edita solo su bloque.
// ---------------------------------------------------------------
// Las fechas del servidor suelen llegar en UTC ("2026-12-04T02:30:00.000Z"). Se convierten a la
// hora local del navegador para mostrarlas y para comparar con "hoy".
const aFecha = (v) => {
  const d = new Date(v);
  return v && !isNaN(d) ? d : null;
};
const fecha = (v) => {
  const d = aFecha(v);
  return d ? d.toLocaleString("sv-SE").slice(0, 16) : "-"; // AAAA-MM-DD HH:mm
};
const fechaLocal = (v) => {
  const d = aFecha(v);
  return d ? d.toLocaleDateString("sv-SE") : ""; // AAAA-MM-DD
};

// Acepta [...] o { clave: [...] } o { data: [...] }
const comoLista = (data, clave) =>
  Array.isArray(data) ? data : data?.[clave] ?? data?.data ?? [];

const badgeCita = (estado) => (
  <span className={estado === "Pendiente" ? "badge text-bg-warning" : "badge text-bg-secondary"}>
    {estado || "-"}
  </span>
);

// ---------------------------------------------------------------
// Fuentes de datos del servidor Node (si alguna ruta es distinta, cámbiala aquí)
// ---------------------------------------------------------------
const FUENTES = {
  clientes: { url: `${API_URL}/optometra/cliente`, clave: "clientes" },
  consultas: { url: `${API_URL}/optometra/consultas`, clave: "consultas" },
  formulas: { url: `${API_URL}/optometra/formulas`, clave: "formulas" },
  agenda: { url: `${API_URL}/agendar-consulta?page=1&limit=100`, clave: "consultas" },
  agendaPendiente: { url: `${API_URL}/agendar-consulta?page=1&limit=100&search=Pendiente`, clave: "consultas" },
  categorias: { url: `${API_URL}/categorias`, clave: "categorias" },
  productos: { url: `${API_URL}/productos`, clave: "productos" },
};

// ---------------------------------------------------------------
// Tarjetas de estadísticas de cada módulo (las 4 de arriba).
// "fuentes" = qué datos necesita; "valor" calcula el número.
// Si una fuente falla, esa tarjeta muestra "-" y las demás siguen funcionando.
// ---------------------------------------------------------------
const hoyLocal = () => new Date().toLocaleDateString("sv-SE"); // AAAA-MM-DD en hora local
const esPendiente = (c) => (c.estado ?? "") === "Pendiente";
const dinero = (n) => `$ ${Math.round(n).toLocaleString("es-CO")}`;

const ESTADISTICAS = {
  optometra: [
    { titulo: "Pacientes", acento: "accent-primary", fuentes: ["clientes"], valor: (d) => d.clientes.length },
    { titulo: "Citas pendientes", acento: "accent-warning", fuentes: ["agendaPendiente"], valor: (d) => d.agendaPendiente.filter(esPendiente).length },
    { titulo: "Consultas registradas", acento: "accent-success", fuentes: ["consultas"], valor: (d) => d.consultas.length },
    { titulo: "Fórmulas emitidas", acento: "accent-danger", fuentes: ["formulas"], valor: (d) => d.formulas.length },
  ],
  caja: [
    { titulo: "Clientes registrados", acento: "accent-primary", fuentes: ["clientes"], valor: (d) => d.clientes.length },
    { titulo: "Citas agendadas", acento: "accent-success", fuentes: ["agenda"], valor: (d) => d.agenda.length },
    { titulo: "Citas pendientes", acento: "accent-warning", fuentes: ["agenda"], valor: (d) => d.agenda.filter(esPendiente).length },
    { titulo: "Citas de hoy", acento: "accent-danger", fuentes: ["agenda"], valor: (d) => d.agenda.filter((c) => fechaLocal(c.fecha_hora) === hoyLocal()).length },
  ],
  compras: [
    { titulo: "Categorías registradas", acento: "accent-primary", fuentes: ["categorias"], valor: (d) => d.categorias.length },
    { titulo: "Categorías activas", acento: "accent-success", fuentes: ["categorias"], valor: (d) => d.categorias.filter((c) => String(c.estado).toLowerCase() !== "inactivo").length },
    { titulo: "Categorías inactivas", acento: "accent-warning", fuentes: ["categorias"], valor: (d) => d.categorias.filter((c) => String(c.estado).toLowerCase() === "inactivo").length },
    { titulo: "Productos registrados", acento: "accent-danger", fuentes: ["productos"], valor: (d) => d.productos.length },
  ],
  bodega: [
    { titulo: "Productos registrados", acento: "accent-primary", fuentes: ["productos"], valor: (d) => d.productos.length },
    { titulo: "Unidades en inventario", acento: "accent-success", fuentes: ["productos"], valor: (d) => d.productos.reduce((t, p) => t + Number(p.stock_actual ?? 0), 0) },
    { titulo: "Productos con stock bajo", acento: "accent-danger", fuentes: ["productos"], valor: (d) => d.productos.filter((p) => Number(p.stock_actual ?? 0) <= Number(p.stock_minimo ?? 0)).length },
    { titulo: "Valor del inventario", acento: "accent-warning", fuentes: ["productos"], valor: (d) => dinero(d.productos.reduce((t, p) => t + Number(p.precio_venta ?? 0) * Number(p.stock_actual ?? 0), 0)) },
  ],
};

const RECIENTES = {
  optometra: {
    titulo: "Últimas citas pendientes",
    fuente: "agendaPendiente",
    filtrar: (f) => (f.estado ?? "") === "Pendiente",
    ordenar: (a, b) => (b.id_agenda ?? 0) - (a.id_agenda ?? 0),
    vacio: "No hay citas pendientes.",
    columnas: [
      { titulo: "#ID", render: (f) => f.id_agenda },
      { titulo: "Paciente", render: (f) => f.cliente || "-" },
      { titulo: "Motivo", render: (f) => f.motivo || "-" },
      { titulo: "Fecha", render: (f) => fecha(f.fecha_hora) },
      { titulo: "Estado", render: (f) => badgeCita(f.estado) },
      {
        titulo: "Acciones",
        // "Atender" abre Agregar consulta con la cita y el paciente ya seleccionados
        render: (f) => (
          <Link
            to="/optometra/agregar-consulta"
            state={{ id_agenda: f.id_agenda, id_cliente: f.id_cliente, numero_documento: f.numero_documento }}
            className="btn btn-sm btn-outline-primary"
          >
            Atender
          </Link>
        ),
      },
    ],
  },

  caja: {
    titulo: "Últimas citas agendadas",
    fuente: "agenda",
    filtrar: () => true,
    ordenar: (a, b) => (b.id_agenda ?? 0) - (a.id_agenda ?? 0),
    vacio: "Aún no hay citas agendadas.",
    columnas: [
      { titulo: "#ID", render: (f) => f.id_agenda },
      { titulo: "Cliente", render: (f) => f.cliente || "-" },
      { titulo: "Motivo", render: (f) => f.motivo || "-" },
      { titulo: "Fecha", render: (f) => fecha(f.fecha_hora) },
      { titulo: "Estado", render: (f) => badgeCita(f.estado) },
      {
        titulo: "Acciones",
        render: () => (
          <Link to="/caja/agendar-consulta" className="btn btn-sm btn-outline-primary">
            Ver agenda
          </Link>
        ),
      },
    ],
  },

  compras: {
    titulo: "Últimas categorías registradas",
    fuente: "categorias",
    filtrar: () => true,
    ordenar: (a, b) => (b.id_categoria ?? b.id ?? 0) - (a.id_categoria ?? a.id ?? 0),
    vacio: "Aún no hay categorías registradas.",
    columnas: [
      { titulo: "#ID", render: (f) => f.id_categoria ?? f.id },
      { titulo: "Categoría", render: (f) => f.nombre_categoria || f.nombre || "-" },
      {
        titulo: "Estado",
        render: (f) => (
          <span className={String(f.estado).toLowerCase() === "inactivo" ? "badge text-bg-secondary" : "badge text-bg-success"}>
            {f.estado || "Activo"}
          </span>
        ),
      },
      {
        titulo: "Acciones",
        render: () => (
          <Link to="/categorias" className="btn btn-sm btn-outline-primary">
            Ver categorías
          </Link>
        ),
      },
    ],
  },

  bodega: {
    titulo: "Productos con stock bajo",
    fuente: "productos",
    filtrar: (p) => Number(p.stock_actual ?? 0) <= Number(p.stock_minimo ?? 0),
    ordenar: (a, b) => Number(a.stock_actual ?? 0) - Number(b.stock_actual ?? 0),
    vacio: "No hay productos con stock bajo.",
    columnas: [
      { titulo: "Código", render: (p) => p.codigo_producto || p.id_producto || "-" },
      { titulo: "Producto", render: (p) => p.nombre || "-" },
      { titulo: "Stock actual", render: (p) => <span className="badge text-bg-danger">{p.stock_actual ?? 0}</span> },
      { titulo: "Stock mínimo", render: (p) => p.stock_minimo ?? 0 },
      {
        titulo: "Acciones",
        render: () => (
          <Link to="/ConsultarProducto" className="btn btn-sm btn-outline-primary">
            Ver inventario
          </Link>
        ),
      },
    ],
  },
};

function DeshboardAdmin() {
  // ---------- Rol del usuario: define qué se muestra ----------
  const usuario = leerUsuario();
  const mods = modulosDe(usuario?.rol);
  const esAdmin = mods.has("administrador");
  const modulosUsuario = ORDEN_MODULOS.filter((m) => mods.has(m));

  const textos = TEXTOS[modulosUsuario[0]] ?? TEXTOS.administrador;
  const acciones = esAdmin
    ? [...ACCIONES.administrador, ...RESUMEN_ADMIN]
    : modulosUsuario.flatMap((m) => ACCIONES[m]);

  // Tabla inferior de los roles que no son administrador
  const moduloActual = modulosUsuario[0];
  const reciente = RECIENTES[moduloActual];
  const estadisticas = ESTADISTICAS[moduloActual] ?? [];
  const [datos, setDatos] = useState({});
  const [cargandoDatos, setCargandoDatos] = useState(!esAdmin);

  const [usuarios, setUsuarios] = useState([]);
  const [roles, setRoles] = useState([]);
  const [logs, setLogs] = useState([]);

  const [cargando, setCargando] = useState(esAdmin);
  const [error, setError] = useState("");

  // Las estadísticas y la tabla de usuarios son solo del administrador,
  // por eso los demás roles no hacen estas consultas.
  useEffect(() => {
    if (!esAdmin) {
      setCargando(false);
      return;
    }

    async function cargarDashboard() {
      try {
        setCargando(true);
        setError("");

        const [respuestaUsuarios, respuestaRoles, respuestaLogs] =
          await Promise.all([
            fetch(URL_USUARIOS),
            fetch(URL_AUTORIZACIONES),
            fetch(URL_LOG_ERRORES),
          ]);

        if (!respuestaUsuarios.ok || !respuestaRoles.ok || !respuestaLogs.ok) {
          throw new Error("No fue posible cargar la información del panel.");
        }

        const dataUsuarios = await respuestaUsuarios.json();
        const dataRoles = await respuestaRoles.json();
        const dataLogs = await respuestaLogs.json();

        setUsuarios(Array.isArray(dataUsuarios) ? dataUsuarios : []);
        setRoles(Array.isArray(dataRoles) ? dataRoles : []);
        setLogs(Array.isArray(dataLogs) ? dataLogs : []);
      } catch (err) {
        console.error("Error al cargar dashboard:", err);
        setError(err.message);
      } finally {
        setCargando(false);
      }
    }

    cargarDashboard();
  }, [esAdmin]);

  // Carga los datos del módulo (estadísticas y tabla). Cada fuente es independiente:
  // si una falla queda en null y solo esa tarjeta/tabla lo muestra.
  useEffect(() => {
    if (esAdmin || !moduloActual) {
      setCargandoDatos(false);
      return;
    }

    const claves = [
      ...new Set([
        ...estadisticas.flatMap((e) => e.fuentes),
        ...(reciente ? [reciente.fuente] : []),
      ]),
    ];

    async function cargarDatos() {
      setCargandoDatos(true);

      const resultados = await Promise.all(
        claves.map(async (k) => {
          try {
            const res = await fetch(FUENTES[k].url);
            if (res.status === 404) return [k, []]; // algunos endpoints responden 404 si no hay registros
            if (!res.ok) return [k, null];
            return [k, comoLista(await res.json(), FUENTES[k].clave)];
          } catch (err) {
            console.error(`Error al cargar ${k}:`, err);
            return [k, null];
          }
        })
      );

      setDatos(Object.fromEntries(resultados));
      setCargandoDatos(false);
    }

    cargarDatos();
  }, [esAdmin, moduloActual]);

  // Valor de cada tarjeta de estadística
  const valorEstadistica = (e) => {
    if (cargandoDatos) return "...";
    if (e.fuentes.some((k) => !Array.isArray(datos[k]))) return "-";
    return e.valor(datos);
  };

  // Filas de la tabla inferior (las 5 más relevantes)
  const listaReciente = reciente ? datos[reciente.fuente] : null;
  const errorReciente = !cargandoDatos && reciente && listaReciente === null;
  const filasReciente = Array.isArray(listaReciente)
    ? listaReciente.filter(reciente.filtrar).sort(reciente.ordenar).slice(0, 5)
    : [];

  const fechaHoy = new Date().toISOString().slice(0, 10);

  const erroresCriticosHoy = logs.filter((log) => {
    const nivel = (log.nivel || "").toLowerCase();
    const fechaLog = String(log.fecha || "").slice(0, 10);

    return (
      (nivel === "crítico" || nivel === "critico") && fechaLog === fechaHoy
    );
  });

  const ultimosUsuarios = usuarios.slice(0, 5);

  return (
    <div className="container mt-4 mb-5">
      <div className="mb-4 text-center">
        <h1 className="fw-bold dashboard-title">
          Bienvenido al {textos.titulo}
        </h1>

        <p className="fs-5 dashboard-subtitle">{textos.subtitulo}</p>
      </div>

      {error && <div className="alert alert-danger">{error}</div>}

      {/* Estadísticas: solo administrador */}
      {esAdmin && (
        <div className="row g-3 mb-4">
          <div className="col-md-6 col-lg-3">
            <div className="card stat-card accent-primary h-100">
              <div className="card-body">
                <p className="stat-label mb-0">Usuarios registrados</p>
                <h2 className="stat-value mb-0">
                  {cargando ? "..." : usuarios.length}
                </h2>
              </div>
            </div>
          </div>

          <div className="col-md-6 col-lg-3">
            <div className="card stat-card accent-success h-100">
              <div className="card-body">
                <p className="stat-label mb-0">Roles disponibles</p>
                <h2 className="stat-value mb-0">
                  {cargando ? "..." : roles.length}
                </h2>
              </div>
            </div>
          </div>

          <div className="col-md-6 col-lg-3">
            <div className="card stat-card accent-danger h-100">
              <div className="card-body">
                <p className="stat-label mb-0">Errores críticos hoy</p>
                <h2 className="stat-value mb-0">
                  {cargando ? "..." : erroresCriticosHoy.length}
                </h2>
              </div>
            </div>
          </div>

          <div className="col-md-6 col-lg-3">
            <div className="card stat-card accent-warning h-100">
              <div className="card-body">
                <p className="stat-label mb-0">Logs del sistema</p>
                <h2 className="stat-value mb-0">
                  {cargando ? "..." : logs.length}
                </h2>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Estadísticas del módulo: cambian según el rol */}
      {!esAdmin && estadisticas.length > 0 && (
        <div className="row g-3 mb-4">
          {estadisticas.map((e) => (
            <div className="col-md-6 col-lg-3" key={e.titulo}>
              <div className={`card stat-card ${e.acento} h-100`}>
                <div className="card-body">
                  <p className="stat-label mb-0">{e.titulo}</p>
                  <h2 className="stat-value mb-0">{valorEstadistica(e)}</h2>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}

      <h3 className="section-title mb-3">Acciones rápidas</h3>

      {/* Acciones rápidas: cambian según el módulo del rol */}
      <div className="row g-3 mb-4">
        {acciones.map((a) => (
          <div className="col-md-4" key={a.to + a.titulo}>
            <Link
              to={a.to}
              className="card action-card h-100 text-decoration-none"
            >
              <div className="card-body">
                <div className={`action-icon ${a.color}`}>{a.icono}</div>
                <div>
                  <h5 className="action-title">{a.titulo}</h5>
                  <p className="action-desc">{a.desc}</p>
                </div>
              </div>
            </Link>
          </div>
        ))}
      </div>

      {/* Últimos usuarios: solo administrador */}
      {esAdmin && (
        <div className="card table-card">
          <div className="card-body p-4">
            <h3 className="section-title mb-3">Últimos usuarios registrados</h3>

            <div className="table-responsive">
              <table className="table align-middle">
                <thead>
                  <tr>
                    <th>#ID</th>
                    <th>Usuario</th>
                    <th>Correo</th>
                    <th>Estado</th>
                    <th>Acciones</th>
                  </tr>
                </thead>

                <tbody>
                  {cargando && (
                    <tr>
                      <td colSpan="5" className="text-center text-muted py-4">
                        Cargando información...
                      </td>
                    </tr>
                  )}

                  {!cargando &&
                    ultimosUsuarios.map((u) => (
                      <tr key={u.id}>
                        <td>{u.id}</td>

                        <td>
                          {[
                            u.primer_nombre,
                            u.segundo_nombre,
                            u.primer_apellido,
                            u.segundo_apellido,
                          ]
                            .filter(Boolean)
                            .join(" ") || "Sin nombre"}
                        </td>

                        <td>{u.correo || "-"}</td>

                        <td>
                          <span
                            className={
                              Number(u.activar_usuario) === 1
                                ? "badge text-bg-success"
                                : "badge text-bg-secondary"
                            }
                          >
                            {Number(u.activar_usuario) === 1 ? "Activo" : "Inactivo"}
                          </span>
                        </td>

                        <td>
                          <Link to="/usuarios" className="btn btn-sm btn-outline-primary">
                            Ver usuarios
                          </Link>
                        </td>
                      </tr>
                    ))}

                  {!cargando && ultimosUsuarios.length === 0 && (
                    <tr>
                      <td colSpan="5" className="text-center text-muted py-4">
                        No se encontraron registros de usuarios en el servidor.
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}

      {/* Tabla inferior del módulo: citas pendientes, categorías, productos... */}
      {!esAdmin && reciente && (
        <div className="card table-card">
          <div className="card-body p-4">
            <h3 className="section-title mb-3">{reciente.titulo}</h3>

            <div className="table-responsive">
              <table className="table align-middle">
                <thead>
                  <tr>
                    {reciente.columnas.map((c) => (
                      <th key={c.titulo}>{c.titulo}</th>
                    ))}
                  </tr>
                </thead>

                <tbody>
                  {cargandoDatos && (
                    <tr>
                      <td colSpan={reciente.columnas.length} className="text-center text-muted py-4">
                        Cargando información...
                      </td>
                    </tr>
                  )}

                  {!cargandoDatos && errorReciente && (
                    <tr>
                      <td colSpan={reciente.columnas.length} className="text-center text-danger py-4">
                        No se pudo cargar la información.
                      </td>
                    </tr>
                  )}

                  {!cargandoDatos && !errorReciente && filasReciente.length === 0 && (
                    <tr>
                      <td colSpan={reciente.columnas.length} className="text-center text-muted py-4">
                        {reciente.vacio}
                      </td>
                    </tr>
                  )}

                  {!cargandoDatos &&
                    !errorReciente &&
                    filasReciente.map((fila, i) => (
                      <tr key={fila.id_agenda ?? fila.id_categoria ?? fila.id_producto ?? fila.id ?? i}>
                        {reciente.columnas.map((c) => (
                          <td key={c.titulo}>{c.render(fila)}</td>
                        ))}
                      </tr>
                    ))}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

export default DeshboardAdmin;