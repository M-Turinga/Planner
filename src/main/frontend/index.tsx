/*
 * Load Grid before the Flow client can create server-side DataGrid
 * components. Without this eager import, the Grid module may remain in a
 * lazy chunk until the user navigates to another view.
 */
import '@vaadin/grid/src/vaadin-grid.js';
import '@vaadin/grid/src/vaadin-grid-column.js';
import '@vaadin/text-area/src/vaadin-text-area.js';
import '@vaadin/date-picker/src/vaadin-date-picker.js';

import { createElement } from 'react';
import { createRoot } from 'react-dom/client';
import { RouterProvider } from 'react-router';
import { router } from 'Frontend/generated/routes.js';

function App() {
    return <RouterProvider router={router} />;
}

const outlet = document.getElementById('outlet')!;
let root = (outlet as any)._root ?? createRoot(outlet);
(outlet as any)._root = root;
root.render(createElement(App));
