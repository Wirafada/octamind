using System;
using System.Collections.Generic;
using System.Drawing;
using System.IO;
using System.Windows.Forms;
using Microsoft.Web.WebView2.Core;
using Microsoft.Web.WebView2.WinForms;
using D = System.Collections.Generic.Dictionary<string, object>;

namespace Octa {
  // Daftar tugas di jendelanya sendiri: bisa di atas aplikasi lain, dikecilkan ke taskbar, dan dilebarkan penuh.
  class JendelaTugas : Form {
    readonly WebView2 w = new WebView2 { Dock = DockStyle.Fill, DefaultBackgroundColor = Color.Black }; readonly Action<D> pesan; readonly Action<JendelaTugas> ubah; bool siap;
    [System.Runtime.InteropServices.DllImport("dwmapi.dll")] static extern int DwmSetWindowAttribute(IntPtr h, int a, ref int v, int s);
    public JendelaTugas(Icon ikon, Rectangle r, bool atas, bool penuh, Action<D> pesan, Action<JendelaTugas> ubah) { this.pesan = pesan; this.ubah = ubah; Text = "OCTAMind Tugas"; if (ikon != null) Icon = ikon; BackColor = Color.Black; StartPosition = FormStartPosition.Manual; FormBorderStyle = FormBorderStyle.Sizable; MinimizeBox = MaximizeBox = ShowInTaskbar = true; MinimumSize = new Size(360, 420); Bounds = r; TopMost = atas; if (penuh) WindowState = FormWindowState.Maximized; Controls.Add(w); }
    protected override void OnHandleCreated(EventArgs e) { base.OnHandleCreated(e); try { int satu = 1; DwmSetWindowAttribute(Handle, 20, ref satu, 4); } catch (DllNotFoundException) { } }
    public async void Muat(CoreWebView2Environment mesin, string web) { try { await w.EnsureCoreWebView2Async(mesin); var c = w.CoreWebView2; c.Settings.AreDefaultContextMenusEnabled = false; c.Settings.IsStatusBarEnabled = false; c.Settings.IsZoomControlEnabled = false; c.Settings.AreBrowserAcceleratorKeysEnabled = false; c.SetVirtualHostNameToFolderMapping("octa.lokal", web, CoreWebView2HostResourceAccessKind.Allow); c.NavigationStarting += (o, a) => { if (!a.Uri.StartsWith("https://octa.lokal/", StringComparison.OrdinalIgnoreCase)) a.Cancel = true; }; c.NewWindowRequested += (o, a) => a.Handled = true; c.WebMessageReceived += (o, a) => { if (!a.Source.StartsWith("https://octa.lokal/", StringComparison.OrdinalIgnoreCase)) return; var m = Inti.Js().Deserialize<D>(a.TryGetWebMessageAsString()); if (Inti.T(m, "k") == "muat") siap = true; pesan(m); }; c.ProcessFailed += (o, a) => { siap = false; try { c.Reload(); } catch (InvalidOperationException) { } }; c.Navigate("https://octa.lokal/tugas.html"); } catch (Exception) { if (!IsDisposed) Close(); throw; } }
    public void Kirim(string json) { if (siap && !IsDisposed && w.CoreWebView2 != null) w.CoreWebView2.PostWebMessageAsJson(json); }
    public Rectangle Tempat { get { return WindowState == FormWindowState.Normal ? Bounds : RestoreBounds; } }
    public void Tampil() { if (WindowState == FormWindowState.Minimized) WindowState = FormWindowState.Normal; Show(); Activate(); W.SetForegroundWindow(Handle); }
    protected override void OnResizeEnd(EventArgs e) { base.OnResizeEnd(e); ubah(this); }
  }
}
