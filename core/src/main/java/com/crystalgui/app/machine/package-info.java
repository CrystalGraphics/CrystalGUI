/**
 * A worked example of an application over server state: one machine on the server, three pages a player opens.
 *
 * <table>
 *   <tr><th>Class</th><th>What it shows</th></tr>
 *   <tr><td>{@link com.crystalgui.app.machine.Machine}</td><td>the state the server owns, and its codec: what crosses,
 *       what a viewer may edit, what is too long to send</td></tr>
 *   <tr><td>{@link com.crystalgui.app.machine.MachineExample}</td><td>the type, its commands, calls and event, the
 *       log's window, and the kind with its pages, opened through the server</td></tr>
 *   <tr><td>{@link com.crystalgui.app.machine.ui.MainPage}</td><td>settings edited where they are shown, a keyed list,
 *       and each way of asking the server</td></tr>
 *   <tr><td>{@link com.crystalgui.app.machine.ui.StreamsPage}</td><td>a log as long as it grows, a window at a time</td></tr>
 * </table>
 *
 * <pre>{@code
 * add.application(MachineExample.KIND);    // a plug-in lists it; its server half runs at common init
 * MachineExample.KIND.open().show();        // a client asks; the server opens it
 * }</pre>
 */
package com.crystalgui.app.machine;
