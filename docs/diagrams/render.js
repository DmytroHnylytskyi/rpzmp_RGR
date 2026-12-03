const fs = require("fs");
const path = require("path");

const dir = __dirname;
const keys = ["architecture", "class-ui", "class-data", "class-diagram", "er-diagram", "er-stations", "er-forecast", "navigation"];
const diagrams = {};
for (const key of keys) {
  diagrams[key] = fs.readFileSync(path.join(dir, `${key}.mmd`), "utf8");
}

const html = `<!doctype html>
<html lang="uk">
<head>
<meta charset="utf-8">
<title>AeroGrid diagrams</title>
<script src="https://cdn.jsdelivr.net/npm/mermaid@11/dist/mermaid.min.js"></script>
<style>
  html, body { margin: 0; padding: 0; background: #ffffff; }
  body { display: flex; justify-content: center; align-items: flex-start;
         padding: 24px; box-sizing: border-box; }
  #c { width: 100%; }
  .mermaid { display: flex; justify-content: center; }
  svg { max-width: 100%; height: auto; }
</style>
</head>
<body>
<div id="c"></div>
<script>
  const diagrams = ${JSON.stringify(diagrams)};
  const key = new URLSearchParams(location.search).get("d") || "architecture";
  mermaid.initialize({
    startOnLoad: false,
    securityLevel: "loose",
    theme: "base",
    themeVariables: {
      fontFamily: "Times New Roman, serif",
      fontSize: "18px",
      primaryColor: "#E8F5E9",
      primaryBorderColor: "#2E7D32",
      primaryTextColor: "#1B1B1B",
      lineColor: "#37474F",
      secondaryColor: "#E3F2FD",
      tertiaryColor: "#FFF8E1"
    },
    flowchart: { htmlLabels: true, curve: "basis" }
  });
  document.getElementById("c").innerHTML =
    '<pre class="mermaid">' + diagrams[key] + '</pre>';
  mermaid.run().then(() => document.body.setAttribute("data-ready", "1"));
</script>
</body>
</html>`;

fs.writeFileSync(path.join(dir, "render.html"), html, "utf8");
console.log("render.html written");
