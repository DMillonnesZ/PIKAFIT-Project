import { AvisosComunicados } from "@/componentes/avisos/AvisosComunicados";
import { LimiteErrores } from "@/componentes/LimiteErrores";
import { ProveedorSesion } from "@/contexto/ProveedorSesion";
import { Enrutador } from "@/rutas/Enrutador";

function App() {
  return (
    <LimiteErrores>
      <ProveedorSesion>
        <Enrutador />
        <AvisosComunicados />
      </ProveedorSesion>
    </LimiteErrores>
  );
}

export default App;
