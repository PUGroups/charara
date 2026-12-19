/* Loads the web game's pure modules into Node the same way the browser (and web/tests) do, so tools can read their data and run their rules. */
const fs = require("fs"), vm = require("vm"), path = require("path");
globalThis.window = globalThis;
const WEB = path.join(__dirname, "..", "web", "js");
module.exports = function load(files) {
  files.forEach(function (f) {
    vm.runInThisContext(fs.readFileSync(path.join(WEB, f + ".js"), "utf8"), { filename: f });
  });
  return globalThis.AL;
};
