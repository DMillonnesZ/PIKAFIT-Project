import { ProveedorSesion } from "@/contexto/ProveedorSesion";
import { Enrutador } from "@/rutas/Enrutador";

function App() {
  return (
    <ProveedorSesion>
      <Enrutador />
    </ProveedorSesion>
  );
}

export default App;