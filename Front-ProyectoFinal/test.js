const r = [
  { name: "ROLE_ADMIN", descripcion: "Administrador" }
];
const detailsMap = {};
r.forEach(x => { detailsMap[x.name] = x; });
console.log(detailsMap["ROLE_ADMIN"].name.replace('ROLE_', '') || "Admin");
