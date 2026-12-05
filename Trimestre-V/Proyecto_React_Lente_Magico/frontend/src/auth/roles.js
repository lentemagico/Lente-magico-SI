// src/auth/roles.js
// Decide qué módulos ve cada rol. Usa el "rol" que ya devuelve tu login de Node
// y que Login.jsx guarda en localStorage ("usuario_logueado").

// Quita tildes y pasa a minúsculas: "Optómetra" -> "optometra"
export const normalizar = (t = "") =>
  String(t).normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase();

export function leerUsuario() {
  try {
    return JSON.parse(localStorage.getItem("usuario_logueado"));
  } catch {
    return null;
  }
}

// ---------------------------------------------------------------
// CONFIGURACIÓN: qué módulos ve cada rol.
// "clave" se busca dentro del nombre del rol (sin tildes ni mayúsculas),
// así "Cajero" y "Caja" coinciden con "caj". AJÚSTALO a los nombres reales
// de tu tabla Autorizacion.
// ---------------------------------------------------------------
const MODULOS_POR_ROL = [
  { clave: "admin", modulos: ["administrador", "optometra", "caja", "compras", "bodega"] }, // ve todo
  { clave: "optometr", modulos: ["optometra"] },
  { clave: "caj", modulos: ["caja"] },
  { clave: "compra", modulos: ["compras"] },
  { clave: "bodeg", modulos: ["bodega"] },
];

// Orden en que se muestran los módulos
export const ORDEN_MODULOS = ["administrador", "optometra", "caja", "compras", "bodega"];

// Conjunto de módulos que puede ver un rol
export function modulosDe(rol) {
  const r = normalizar(rol);
  const set = new Set();
  MODULOS_POR_ROL.forEach(({ clave, modulos }) => {
    if (r.includes(clave)) modulos.forEach((m) => set.add(m));
  });
  return set;
}

// true si el usuario logueado puede ver ese módulo
export const puedeVer = (modulo) => modulosDe(leerUsuario()?.rol).has(modulo);

// A dónde mandar al usuario según su rol: todos llegan al inicio "/",
// donde el dashboard se adapta a su módulo. Sin módulos -> pantalla de "sin acceso".
export function rutaPorRol(rol) {
  return modulosDe(rol).size > 0 ? "/" : "/sin-acceso";
}