/*
 * The SQLite web worker behind androidx.sqlite's WebWorkerSQLiteDriver, which Room uses in the
 * browser. It speaks the driver's message protocol (open, prepare, step, close) and runs SQLite
 * WASM, storing databases in the Origin Private File System so match history survives reloads.
 *
 * Adapted from the androidx reference worker (Apache License 2.0):
 * https://github.com/androidx/androidx/blob/androidx-main/sqlite/sqlite-web-worker-test/web-worker/worker.js
 */
import sqlite3InitModule from '@sqlite.org/sqlite-wasm';

let sqlite3 = null;

const databases = new Map(); // databaseId -> sqlite3.oo1.DB
const statements = new Map(); // statementId -> sqlite3.oo1.Stmt

let nextDatabaseId = 0;
let nextStatementId = 0;

/**
 * Opens a database in OPFS. OPFS needs SharedArrayBuffer, so the page must be cross-origin isolated
 * (served with COOP/COEP headers). Without it, falls back to an in-memory database: the app still
 * works, but its history is lost when the page closes.
 */
function openDatabase(fileName) {
    if (sqlite3.oo1.OpfsDb) {
        return new sqlite3.oo1.OpfsDb(fileName);
    }
    console.warn('DartScore: OPFS is unavailable, so match history will not be saved. ' +
        'Serve the page with Cross-Origin-Opener-Policy and Cross-Origin-Embedder-Policy headers.');
    return new sqlite3.oo1.DB(':memory:');
}

function openRequest(id, requestData) {
    try {
        const databaseId = nextDatabaseId++;
        databases.set(databaseId, openDatabase(requestData.fileName));
        postMessage({id, data: {databaseId}});
    } catch (error) {
        postMessage({id, error: error.message});
    }
}

function prepareRequest(id, requestData) {
    const database = databases.get(requestData.databaseId);
    if (!database) {
        postMessage({id, error: 'Invalid database ID: ' + requestData.databaseId});
        return;
    }
    try {
        const statement = database.prepare(requestData.sql);
        const statementId = nextStatementId++;
        statements.set(statementId, statement);
        const columnNames = [];
        for (let i = 0; i < statement.columnCount; i++) {
            columnNames.push(sqlite3.capi.sqlite3_column_name(statement, i));
        }
        postMessage({
            id,
            data: {
                statementId,
                parameterCount: sqlite3.capi.sqlite3_bind_parameter_count(statement),
                columnNames,
            },
        });
    } catch (error) {
        postMessage({id, error: error.message});
    }
}

function stepRequest(id, requestData) {
    const statement = statements.get(requestData.statementId);
    if (!statement) {
        postMessage({id, error: 'Invalid statement ID: ' + requestData.statementId});
        return;
    }
    try {
        const rows = [];
        const columnTypes = [];
        statement.reset();
        statement.clearBindings();
        for (let i = 0; i < requestData.bindings.length; i++) {
            statement.bind(i + 1, requestData.bindings[i]);
        }
        while (statement.step()) {
            if (!columnTypes.length) {
                for (let i = 0; i < statement.columnCount; i++) {
                    columnTypes.push(sqlite3.capi.sqlite3_column_type(statement, i));
                }
            }
            rows.push(statement.get([]));
        }
        postMessage({id, data: {rows, columnTypes}});
    } catch (error) {
        postMessage({id, error: error.message});
    }
}

/** One-way: no success response is sent. */
function closeRequest(id, requestData) {
    if (requestData.statementId != null) {
        const statement = statements.get(requestData.statementId);
        if (!statement) {
            postMessage({id, error: 'Invalid statement ID: ' + requestData.statementId});
            return;
        }
        try {
            statement.finalize();
            statements.delete(requestData.statementId);
        } catch (error) {
            postMessage({id, error: error.message});
        }
    }
    if (requestData.databaseId != null) {
        const database = databases.get(requestData.databaseId);
        if (!database) {
            postMessage({id, error: 'Invalid database ID: ' + requestData.databaseId});
            return;
        }
        try {
            database.close();
            databases.delete(requestData.databaseId);
        } catch (error) {
            postMessage({id, error: error.message});
        }
    }
}

const commands = {
    open: openRequest,
    prepare: prepareRequest,
    step: stepRequest,
    close: closeRequest,
};

function handleMessage(event) {
    const request = event.data;
    if (request.data == null) {
        postMessage({id: request.id, error: "Invalid request, missing 'data'."});
        return;
    }
    const handler = commands[request.data.cmd];
    if (handler) {
        handler(request.id, request.data);
    } else {
        postMessage({id: request.id, error: "Invalid request, unknown command: '" + request.data.cmd + "'."});
    }
}

// Requests that arrive while SQLite WASM is still loading wait here.
const pending = [];
onmessage = (event) => {
    if (sqlite3) {
        handleMessage(event);
    } else {
        pending.push(event);
    }
};

sqlite3InitModule().then((instance) => {
    sqlite3 = instance;
    while (pending.length) {
        handleMessage(pending.shift());
    }
});
