// Unisce e minimizza i fogli di stile e gli script dell'app in tre file (atelier.min.css,
// atelier-core.min.js, atelier-extra.min.js). L'ordine è quello di prima: cambia solo il numero
// di richieste e il peso. Da rilanciare dopo ogni modifica ai sorgenti: node tools/bundle.mjs
import { readFileSync, writeFileSync } from "node:fs";
import { execFileSync } from "node:child_process";

const read = (f) => readFileSync(new URL(`../${f}`, import.meta.url), "utf8");
const minify = (text, loader) =>
  execFileSync("npx", ["--yes", "esbuild@0.25.5", "--minify", `--loader=${loader}`], { input: text, maxBuffer: 64 << 20 }).toString();

const css = ["style", "atelier-premium", "atelier-v3", "atelier-v3-features", "atelier-ios", "atelier-theme", "atelier-minimal", "atelier-palette", "atelier-v2", "atelier-euganeo", "atelier-prada", "atelier-editorial", "atelier-reference", "atelier-final", "atelier-android16"];
// Gli script che partono subito (senza defer), nell'ordine in cui comparivano in index.html.
const core = ["app", "plan", "atelier-v3-features", "atelier-v3-week", "drive-sync"];
// Quelli con defer, che partono dopo, sempre in ordine.
const extra = ["atelier-v3-layout", "wardrobe-experience", "atelier-tools", "atelier-i18n", "atelier-ios", "atelier-studio", "atelier-feel", "atelier-theme", "atelier-minimal", "atelier-v2", "atelier-euganeo", "atelier-editorial", "atelier-reference", "atelier-android16"];

const join = (names, ext, sep) => names.map((n) => read(`${n}.${ext}`)).join(sep);
writeFileSync(new URL("../atelier.min.css", import.meta.url), minify(join(css, "css", "\n"), "css"));
writeFileSync(new URL("../atelier-core.min.js", import.meta.url), minify(join(core, "js", "\n;\n"), "js"));
writeFileSync(new URL("../atelier-extra.min.js", import.meta.url), minify(join(extra, "js", "\n;\n"), "js"));
console.log("Bundle aggiornati");
