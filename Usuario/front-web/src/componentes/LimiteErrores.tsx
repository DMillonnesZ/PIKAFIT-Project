import { Component, type ErrorInfo, type ReactNode } from "react";
import { PaginaError } from "@/paginas/errores/PaginaError";

interface Props {
  children: ReactNode;
}

interface Estado {
  fallo: boolean;
}

/**
 * Red de seguridad de toda la app: si React falla al dibujar algo, muestra la página de error 500
 * en lugar de dejar la pantalla en blanco. React exige que este componente sea una clase.
 */
export class LimiteErrores extends Component<Props, Estado> {
  state: Estado = { fallo: false };

  static getDerivedStateFromError(): Estado {
    return { fallo: true };
  }

  componentDidCatch(error: Error, info: ErrorInfo) {
    if (import.meta.env.DEV) console.error(error, info.componentStack);
  }

  render() {
    return this.state.fallo ? <PaginaError tipo="500" /> : this.props.children;
  }
}
