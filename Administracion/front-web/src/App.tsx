import { LimiteErrores } from "@/componentes/LimiteErrores";
import { ProveedorSesion } from "@/contexto/ProveedorSesion";
import { Enrutador } from "@/rutas/Enrutador";

function App() {
  return (
    <LimiteErrores>
      <ProveedorSesion>
        <Enrutador />
      </ProveedorSesion>
    </LimiteErrores>
  );
}

export default App;
