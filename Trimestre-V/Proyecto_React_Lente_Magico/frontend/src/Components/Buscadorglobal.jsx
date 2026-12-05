import { Link, useNavigate } from "react-router-dom";
import { Dropdown } from "react-bootstrap";

// Lee del localStorage los datos de quien inició sesión
function obtenerUsuario() {
    const dato = localStorage.getItem("usuario_logueado");
    try {
        return JSON.parse(dato);
    } catch {
        return null; 
    }
}


function IconoUsuario() {
    return (
        <svg width="22" height="22" viewBox="0 0 24 24" fill="none"
            stroke="currentColor" strokeWidth="2"
            strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
            <circle cx="12" cy="8" r="4" />
            <path d="M4 21c0-4 3.6-7 8-7s8 3 8 7" />
        </svg>
    );
}


function BuscadorGlobal() {
    const navigate = useNavigate();
    const usuario = obtenerUsuario();


    const correo = usuario?.correo || usuario?.email || "Correo no disponible";
    const rol = usuario?.rol || usuario?.nombre_rol || "Rol no disponible";

    const handleLogout = () => {
        localStorage.removeItem("usuario_logueado");
        navigate("/login");
    };

    return (
        <div
            className="d-flex justify-content-end align-items-center gap-3 px-4"
            style={{
                position: "fixed",
                top: 0,
                left: 0,
                right: 0,
                height: "64px",
                backgroundColor: "#0d6efd",
                zIndex: 1030,
            }}
        >
    
            <Link
                to="/"
                className="position-absolute top-50 start-50 translate-middle text-white text-decoration-none text-nowrap fs-2 fw-bold lh-1"
            >
                Lente Mágico
            </Link>

          
            <Dropdown align="end">
                <Dropdown.Toggle
                    variant="outline-light"
                    bsPrefix="btn" // quita la flechita del menú desplegable
                    className="rounded-circle d-flex justify-content-center align-items-center p-0"
                    style={{ width: "40px", height: "40px" }}
                    aria-label="Ver usuario"
                >
                    <IconoUsuario />
                </Dropdown.Toggle>

                <Dropdown.Menu>
                    <Dropdown.Header>Sesión iniciada como</Dropdown.Header>
                    <Dropdown.ItemText className="fw-bold">{correo}</Dropdown.ItemText>
                    <Dropdown.Divider />
                    <Dropdown.ItemText>
                        <small className="text-muted">Rol: {rol}</small>
                    </Dropdown.ItemText>
                </Dropdown.Menu>
            </Dropdown>

            <button type="button" className="btn btn-outline-light" onClick={handleLogout}>
                Cerrar sesión
            </button>
        </div>
    );
}

export default BuscadorGlobal;