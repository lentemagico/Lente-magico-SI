import { useState } from "react"; // CAMBIO: importar useState
import { BrowserRouter, Routes, Route, useLocation, Navigate } from "react-router-dom";

import "bootstrap/dist/css/bootstrap.min.css";
import Nav from "./Components/Nav";
import Footer from "./Components/Footer";
import BuscadorGlobal from "./Components/Buscadorglobal"; // NUEVO: buscador fijo en todas las páginas
import Login from "./Pages/Login/Login";
import Recuperar from "./Pages/Login/Recuperar";
import RestablecerContrasena from "./Pages/Login/RestablecerContrasena";
{
  /* Admin */
}
import DeshboardAdmin from "./Components/DeshboardAdmin";
import Usuarios from "./Pages/Administrador/Usuarios";
import Autorizaciones from "./Pages/Administrador/Autorizacion";
import LogErrores from "./Pages/Administrador/LogErrores";

{
  /*Módulo Optometra*/
}
import HistoriaClinica from "./Pages/Optometra/HistoriaClinica";
import AgregarConsulta from "./Pages/Optometra/AgregarConsulta";
import GenerarFormula from "./Pages/Optometra/GenerarFormula";
import Antecedentes from "./Pages/Optometra/Antecedentes";

{
  /* caja-venta */
}

import ConsultarCliente from "./Pages/Caja-venta/ConsultarCliente";
import RegistrarDatosCliente from "./Pages/Caja-venta/RegistrarDatosCliente";
import AgendarConsulta from "./Pages/Caja-venta/AgendarConsulta";
import RegistrarServicio from "./Pages/Caja-venta/RegistrarServicio";
import ConfirmarVenta from "./Pages/Caja-venta/ConfirmarVenta";
import VisualizarVenta from "./Pages/Caja-venta/VisualizarVenta";
import VisualizarProductoVendido from "./Pages/Caja-venta/VisualizarProductoVendido";
import CantidadProductosVendidos from "./Pages/Caja-venta/CantidadProductosVendidos";
import PrecioCadaProducto from "./Pages/Caja-venta/PrecioCadaProducto";
import FormasPago from "./Pages/Caja-venta/FormasPago";
import Efectivo from "./Pages/Caja-venta/Efectivo";
import TarjetaCredito from "./Pages/Caja-venta/TarjetaCredito";
import TarjetaDebito from "./Pages/Caja-venta/TarjetaDebito";
import ConfirmacionBanco from "./Pages/Caja-venta/ConfirmacionBanco";
import Plataformas from "./Pages/Caja-venta/Plataformas";
import "./Styles/estilosproyecto.css";

{
  /* Compra-bodega */
}
import "./Styles/Stylec.css";
import ConsultarProveedores from "./Pages/Compra-bodega/Proveedores.jsx";
import Categorias from "./Pages/Compra-bodega/Categorias.jsx";
import RegistroCompras from "./Pages/Compra-bodega/Registrocompras.jsx";
import ConsultarProducto from "./Pages/Compra-bodega/ConsultarProducto.jsx";

// NUEVO: control de acceso por rol
import { leerUsuario, modulosDe, puedeVer, rutaPorRol } from "./auth/roles";

// 1) Si no hay usuario logueado (localStorage), redirige al login.
// 2) NUEVO: si la ruta pertenece a un módulo ("administrador", "optometra",
//    "caja", "compras" o "bodega") y el rol del usuario no lo tiene,
//    lo manda a su inicio en vez de mostrar la página.
function verificarSesion(elemento, modulo) {
  const usuarioLogueado = localStorage.getItem("usuario_logueado");

  if (!usuarioLogueado) {
    return <Navigate to="/login" replace />;
  }

  if (modulo && !puedeVer(modulo)) {
    return <Navigate to={rutaPorRol(leerUsuario()?.rol)} replace />;
  }

  return elemento;
}

// NUEVO: pantalla de inicio "/". Todos los roles ven el dashboard, que se adapta
// a su módulo. Si el rol no tiene ningún módulo, va a "sin acceso".
function Inicio() {
  const usuario = leerUsuario();
  if (modulosDe(usuario?.rol).size === 0) return <Navigate to="/sin-acceso" replace />;
  return <DeshboardAdmin />;
}

// NUEVO: para roles sin ningún módulo asignado
function SinAcceso() {
  return (
    <div className="container mt-5 text-center">
      <h4>Tu rol no tiene módulos disponibles.</h4>
      <p className="text-muted">Pide al administrador que te asigne una autorización.</p>
    </div>
  );
}

function AppRoutes() {
  const location = useLocation();
  const paginasSinNav = ["/login", "/recuperar" , "/restablecer"];

  const ocultarNav = paginasSinNav.includes(location.pathname);

  // CAMBIO: estado que controla si el nav está desplegado
  const [navAbierto, setNavAbierto] = useState(true);

  return (

    <div className={`app ${!ocultarNav && navAbierto ? "con-nav" : ""}`}>

      {!ocultarNav && <Nav abierto={navAbierto} setAbierto={setNavAbierto} />}


      {!ocultarNav && <BuscadorGlobal />}


      <main className="contenido" style={{ paddingTop: ocultarNav ? undefined : "64px" }}>
        <Routes>
          <Route path="/" element={verificarSesion(<Inicio />)} />
          <Route path="/sin-acceso" element={verificarSesion(<SinAcceso />)} />

          {/* Administrador */}
          <Route path="/usuarios" element={verificarSesion(<Usuarios />, "administrador")} />
          <Route path="/autorizaciones" element={verificarSesion(<Autorizaciones />, "administrador")} />
          <Route path="/log-errores" element={verificarSesion(<LogErrores />, "administrador")} />

          <Route path="/login" element={<Login />} />
          <Route path="/recuperar" element={<Recuperar />} />
          <Route path="/restablecer" element={<RestablecerContrasena />} />

          {/* Optómetra */}
          <Route path="/optometra/historia-clinica" element={verificarSesion(<HistoriaClinica />, "optometra")} />
          <Route path="/optometra/agregar-consulta" element={verificarSesion(<AgregarConsulta />, "optometra")} />
          <Route path="/optometra/generar-formula" element={verificarSesion(<GenerarFormula />, "optometra")} />
          <Route path="/optometra/antecedentes" element={verificarSesion(<Antecedentes />, "optometra")} />

          {/* caja-venta */}

          <Route path="/caja/consultar-cliente" element={verificarSesion(<ConsultarCliente />, "caja")} />
          <Route path="/caja/registrar-datos-cliente" element={verificarSesion(<RegistrarDatosCliente />, "caja")} />
          <Route path="/caja/agendar-consulta" element={verificarSesion(<AgendarConsulta />, "caja")} />
          <Route path="/caja/registrar-servicio" element={verificarSesion(<RegistrarServicio />, "caja")} />

          <Route path="/caja/confirmar-venta" element={verificarSesion(<ConfirmarVenta />, "caja")} />
          <Route path="/caja/visualizar-venta" element={verificarSesion(<VisualizarVenta />, "caja")} />
          <Route path="/caja/visualizar-producto-vendido" element={verificarSesion(<VisualizarProductoVendido />, "caja")} />
          <Route path="/caja/cantidad-productos-vendidos" element={verificarSesion(<CantidadProductosVendidos />, "caja")} />
          <Route path="/caja/precio-cada-producto" element={verificarSesion(<PrecioCadaProducto />, "caja")} />
          <Route path="/caja/formas-pago" element={verificarSesion(<FormasPago />, "caja")} />
          <Route path="/caja/efectivo" element={verificarSesion(<Efectivo />, "caja")} />
          <Route path="/caja/tarjeta-credito" element={verificarSesion(<TarjetaCredito />, "caja")} />
          <Route path="/caja/tarjeta-debito" element={verificarSesion(<TarjetaDebito />, "caja")} />
          <Route path="/caja/confirmacion-banco" element={verificarSesion(<ConfirmacionBanco />, "caja")} />
          <Route path="/caja/plataformas" element={verificarSesion(<Plataformas />, "caja")} />

          {/* Compra-bodega */}
          <Route path="/consultar-proveedores" element={verificarSesion(<ConsultarProveedores />, "compras")} />
          <Route path="/categorias" element={verificarSesion(<Categorias />, "compras")} />
          <Route path="/registro-compras" element={verificarSesion(<RegistroCompras />, "compras")} />
          <Route path="/ConsultarProducto" element={verificarSesion(<ConsultarProducto />, "bodega")} />
        </Routes>
      </main>

      {!ocultarNav && <Footer />}
    </div>
  );
}

function App() {
  return (
    <BrowserRouter>
      <AppRoutes />
    </BrowserRouter>
  );
}

export default App;