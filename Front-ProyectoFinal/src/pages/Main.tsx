import PrincipalPage from "./PrincipalPage";

export default function Main() {
  return (
    <div className="d-flex flex-column justify-content-between">
      <div className="d-flex flex-row">
        <h1>Página Principal</h1>
      </div>
      <div>
        <PrincipalPage />
      </div>
    </div>
  );
}
