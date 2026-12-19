/* Loads game scripts into the Node global the same way the browser loads them (classic scripts, one shared AL). */
const fs = require("fs"), vm = require("vm"), path = require("path");
globalThis.window = globalThis;
module.exports = function load(files) {
  files.forEach(function (f) {
    vm.runInThisContext(fs.readFileSync(path.join(__dirname, "../js/" + f + ".js"), "utf8"), { filename: f });
  });
};
