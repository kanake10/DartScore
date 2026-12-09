// SQLite WASM keeps the match history in the Origin Private File System, which needs
// SharedArrayBuffer, which browsers only allow on cross-origin isolated pages.
// These headers isolate the dev server; production hosting must send the same two.
config.devServer = config.devServer || {};
config.devServer.headers = {
    ...(config.devServer.headers || {}),
    "Cross-Origin-Opener-Policy": "same-origin",
    "Cross-Origin-Embedder-Policy": "require-corp",
};
