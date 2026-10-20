const LETRAS = ["P", "I", "K", "A"];

function App() {
  return (
    <main style={{ margin: "auto", textAlign: "center" }}>
      <h1
        style={{
          fontFamily: "var(--fuente-titulo)",
          fontStyle: "italic",
          fontWeight: 900,
          fontSize: "var(--texto-gigante)",
          lineHeight: 1,
          color: "var(--color-texto-fuerte)",
        }}
      >
        {LETRAS.map((letra, i) => (
          <span key={letra} className="anim-letra-caer" style={{ "--retraso": `${i * 60}ms` } as React.CSSProperties}>
            {letra}
          </span>
        ))}
        <span className="anim-neon" style={{ color: "var(--color-primario)", "--retraso": "400ms" } as React.CSSProperties}>
          FIT
        </span>
      </h1>
      <p className="anim-entrar-arriba" style={{ color: "var(--color-texto-suave)", "--retraso": "700ms" } as React.CSSProperties}>
        Portal del equipo
      </p>
    </main>
  );
}

export default App;