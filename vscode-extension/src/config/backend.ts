import * as os from 'node:os';
import * as path from 'node:path';

export const BACKEND_VERSION = '0.1.0';

export const BACKEND_FILENAME = 'ARGUS-windows-x64.zip';

export const BACKEND_URL =
    `https://github.com/Javierub32/ARGUS/releases/download/` +
    `v${BACKEND_VERSION}/${BACKEND_FILENAME}`;

export const ARGUS_HOME = path.join(os.homedir(), '.argus');

export const BACKEND_HOME = path.join(ARGUS_HOME,'backend');

export const BACKEND_DIRECTORY = path.join(BACKEND_HOME, BACKEND_VERSION, 'ARGUS');

export const BACKEND_EXECUTABLE = path.join(BACKEND_DIRECTORY, 'argus.exe');