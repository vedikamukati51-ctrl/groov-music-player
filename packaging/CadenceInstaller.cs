using System;
using System.Diagnostics;
using System.Drawing;
using System.IO;
using System.IO.Compression;
using System.Reflection;
using System.Runtime.InteropServices;
using System.Threading.Tasks;
using System.Windows.Forms;
using Microsoft.Win32;

[assembly: AssemblyTitle("GROOV Music Player Setup")]
[assembly: AssemblyProduct("GROOV")]
[assembly: AssemblyCompany("GROOV Audio")]
[assembly: AssemblyVersion("1.0.0.0")]

namespace GroovInstaller
{
    internal static class Program
    {
        [STAThread]
        private static void Main()
        {
            Application.EnableVisualStyles();
            Application.SetCompatibleTextRenderingDefault(false);
            Application.Run(new SetupForm());
        }
    }

    internal sealed class SetupForm : Form
    {
        private readonly TextBox pathBox = new TextBox();
        private readonly CheckBox desktopShortcutBox = new CheckBox();
        private readonly CheckBox startMenuBox = new CheckBox();
        private readonly CheckBox launchAfterBox = new CheckBox();
        private readonly ProgressBar progressBar = new ProgressBar();
        private readonly Label statusLabel = new Label();
        private readonly Button installBtn = new Button();
        private readonly Button browseBtn = new Button();
        private readonly Button cancelBtn = new Button();

        private bool installCompleted = false;
        private string installedExePath = "";

        public SetupForm()
        {
            Text = "GROOV 1.0.0 Setup";
            FormBorderStyle = FormBorderStyle.FixedDialog;
            MaximizeBox = false;
            MinimizeBox = true;
            StartPosition = FormStartPosition.CenterScreen;
            ClientSize = new Size(520, 360);
            BackColor = Color.FromArgb(249, 246, 252);
            ForeColor = Color.FromArgb(47, 43, 67);
            Font = new Font("Segoe UI", 9.5f);

            LoadEmbeddedIcon();
            BuildUi();
        }

        private void LoadEmbeddedIcon()
        {
            try
            {
                using (Stream s = Assembly.GetExecutingAssembly().GetManifestResourceStream("groov.ico"))
                {
                    if (s != null)
                    {
                        Icon = new Icon(s);
                    }
                }
            }
            catch { }
        }

        private void BuildUi()
        {
            Panel header = new Panel
            {
                Dock = DockStyle.Top,
                Height = 86,
                BackColor = Color.FromArgb(236, 230, 248),
                Padding = new Padding(18, 14, 18, 12)
            };

            PictureBox logoBox = new PictureBox
            {
                Size = new Size(56, 56),
                Location = new Point(18, 15),
                SizeMode = PictureBoxSizeMode.Zoom
            };
            try
            {
                using (Stream s = Assembly.GetExecutingAssembly().GetManifestResourceStream("groov-logo.png"))
                {
                    if (s != null) logoBox.Image = Image.FromStream(s);
                }
            }
            catch { }

            Label title = new Label
            {
                Text = "Install GROOV Music Player",
                Font = new Font("Segoe UI", 14f, FontStyle.Bold),
                ForeColor = Color.FromArgb(45, 40, 68),
                Location = new Point(88, 16),
                AutoSize = true
            };

            Label sub = new Label
            {
                Text = "Version 1.0.0  •  Desktop Local Audio Player (Java Swing)",
                Font = new Font("Segoe UI", 9.5f),
                ForeColor = Color.FromArgb(112, 104, 140),
                Location = new Point(90, 46),
                AutoSize = true
            };

            header.Controls.Add(logoBox);
            header.Controls.Add(title);
            header.Controls.Add(sub);

            Label destLabel = new Label
            {
                Text = "Destination Folder:",
                Location = new Point(22, 106),
                AutoSize = true,
                ForeColor = Color.FromArgb(58, 52, 82)
            };

            string defaultDir = Path.Combine(
                Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
                "Programs",
                "GROOV"
            );

            pathBox.Text = defaultDir;
            pathBox.Location = new Point(22, 130);
            pathBox.Size = new Size(388, 26);
            pathBox.BackColor = Color.White;
            pathBox.ForeColor = Color.FromArgb(47, 43, 67);
            pathBox.BorderStyle = BorderStyle.FixedSingle;

            browseBtn.Text = "Browse...";
            browseBtn.Location = new Point(418, 129);
            browseBtn.Size = new Size(80, 28);
            browseBtn.FlatStyle = FlatStyle.Flat;
            browseBtn.BackColor = Color.FromArgb(228, 222, 246);
            browseBtn.ForeColor = Color.FromArgb(47, 43, 67);
            browseBtn.Click += (s, e) => ChooseFolder();

            startMenuBox.Text = "Create Start Menu shortcut";
            startMenuBox.Checked = true;
            startMenuBox.Location = new Point(24, 172);
            startMenuBox.AutoSize = true;

            desktopShortcutBox.Text = "Create Desktop shortcut";
            desktopShortcutBox.Checked = true;
            desktopShortcutBox.Location = new Point(24, 198);
            desktopShortcutBox.AutoSize = true;

            launchAfterBox.Text = "Launch GROOV after installation";
            launchAfterBox.Checked = true;
            launchAfterBox.Location = new Point(24, 224);
            launchAfterBox.AutoSize = true;

            statusLabel.Text = "Click Install to set up GROOV on your computer.";
            statusLabel.Location = new Point(22, 260);
            statusLabel.Size = new Size(476, 20);
            statusLabel.ForeColor = Color.FromArgb(112, 104, 140);

            progressBar.Location = new Point(22, 284);
            progressBar.Size = new Size(476, 18);
            progressBar.Minimum = 0;
            progressBar.Maximum = 100;

            installBtn.Text = "Install";
            installBtn.Location = new Point(318, 316);
            installBtn.Size = new Size(88, 30);
            installBtn.FlatStyle = FlatStyle.Flat;
            installBtn.FlatAppearance.BorderSize = 0;
            installBtn.BackColor = Color.FromArgb(110, 196, 184);
            installBtn.ForeColor = Color.White;
            installBtn.Font = new Font("Segoe UI", 9.5f, FontStyle.Bold);
            installBtn.Click += async (s, e) => await OnInstallClickedAsync();

            cancelBtn.Text = "Cancel";
            cancelBtn.Location = new Point(412, 316);
            cancelBtn.Size = new Size(86, 30);
            cancelBtn.FlatStyle = FlatStyle.Flat;
            cancelBtn.BackColor = Color.FromArgb(228, 222, 246);
            cancelBtn.ForeColor = Color.FromArgb(47, 43, 67);
            cancelBtn.Click += (s, e) => Close();

            Controls.Add(header);
            Controls.Add(destLabel);
            Controls.Add(pathBox);
            Controls.Add(browseBtn);
            Controls.Add(startMenuBox);
            Controls.Add(desktopShortcutBox);
            Controls.Add(launchAfterBox);
            Controls.Add(statusLabel);
            Controls.Add(progressBar);
            Controls.Add(installBtn);
            Controls.Add(cancelBtn);
        }

        private void ChooseFolder()
        {
            using (FolderBrowserDialog dlg = new FolderBrowserDialog())
            {
                dlg.Description = "Select installation folder for GROOV";
                dlg.SelectedPath = pathBox.Text;
                if (dlg.ShowDialog(this) == DialogResult.OK)
                {
                    pathBox.Text = Path.Combine(dlg.SelectedPath, "GROOV");
                }
            }
        }

        private async Task OnInstallClickedAsync()
        {
            if (installCompleted)
            {
                if (launchAfterBox.Checked && File.Exists(installedExePath))
                {
                    Process.Start(new ProcessStartInfo(installedExePath)
                    {
                        WorkingDirectory = Path.GetDirectoryName(installedExePath),
                        UseShellExecute = true
                    });
                }
                Close();
                return;
            }

            string targetDir = pathBox.Text.Trim();
            if (string.IsNullOrEmpty(targetDir))
            {
                MessageBox.Show(this, "Please select a valid installation folder.", "Invalid Path",
                    MessageBoxButtons.OK, MessageBoxIcon.Warning);
                return;
            }

            installBtn.Enabled = false;
            browseBtn.Enabled = false;
            pathBox.Enabled = false;
            statusLabel.Text = "Extracting application files...";
            progressBar.Value = 5;

            try
            {
                await Task.Run(() => PerformInstall(targetDir, startMenuBox.Checked, desktopShortcutBox.Checked));
                progressBar.Value = 100;
                statusLabel.Text = "Installation complete! GROOV is ready.";
                installCompleted = true;
                installBtn.Text = "Finish";
                installBtn.Enabled = true;
                cancelBtn.Enabled = false;
            }
            catch (Exception ex)
            {
                statusLabel.Text = "Installation failed.";
                installBtn.Enabled = true;
                browseBtn.Enabled = true;
                pathBox.Enabled = true;
                MessageBox.Show(this, "Installation error:\n" + ex.Message, "Setup Error",
                    MessageBoxButtons.OK, MessageBoxIcon.Error);
            }
        }

        private void PerformInstall(string targetDir, bool createStartMenu, bool createDesktop)
        {
            Directory.CreateDirectory(targetDir);

            using (Stream zipStream = Assembly.GetExecutingAssembly().GetManifestResourceStream("GROOVPayload.zip"))
            {
                if (zipStream == null)
                {
                    throw new InvalidOperationException("Embedded installer payload is missing.");
                }
                using (ZipArchive archive = new ZipArchive(zipStream, ZipArchiveMode.Read))
                {
                    int total = Math.Max(1, archive.Entries.Count);
                    int done = 0;
                    foreach (ZipArchiveEntry entry in archive.Entries)
                    {
                        string destPath = Path.GetFullPath(Path.Combine(targetDir, entry.FullName));
                        if (!destPath.StartsWith(Path.GetFullPath(targetDir), StringComparison.OrdinalIgnoreCase))
                        {
                            continue;
                        }
                        if (string.IsNullOrEmpty(entry.Name))
                        {
                            Directory.CreateDirectory(destPath);
                        }
                        else
                        {
                            Directory.CreateDirectory(Path.GetDirectoryName(destPath));
                            entry.ExtractToFile(destPath, true);
                        }
                        done++;
                        int pct = Math.Min(90, 5 + (done * 85) / total);
                        BeginInvoke((Action)(() => progressBar.Value = pct));
                    }
                }
            }

            // Save custom icon next to app for shortcuts
            string icoPath = Path.Combine(targetDir, "groov.ico");
            using (Stream icoStream = Assembly.GetExecutingAssembly().GetManifestResourceStream("groov.ico"))
            {
                if (icoStream != null)
                {
                    using (FileStream fs = File.Create(icoPath))
                    {
                        icoStream.CopyTo(fs);
                    }
                }
            }

            installedExePath = Path.Combine(targetDir, "GROOV.exe");
            string uninstallBat = Path.Combine(targetDir, "Uninstall.bat");
            File.WriteAllText(uninstallBat,
                "@echo off\r\n" +
                "echo Uninstalling GROOV Music Player...\r\n" +
                "reg delete \"HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Uninstall\\GroovMusicPlayer\" /f >nul 2>&1\r\n" +
                "del /f /q \"%APPDATA%\\Microsoft\\Windows\\Start Menu\\Programs\\GROOV\\GROOV.lnk\" >nul 2>&1\r\n" +
                "rmdir /s /q \"%APPDATA%\\Microsoft\\Windows\\Start Menu\\Programs\\GROOV\" >nul 2>&1\r\n" +
                "del /f /q \"%USERPROFILE%\\Desktop\\GROOV.lnk\" >nul 2>&1\r\n" +
                "start \"\" cmd /c \"timeout /t 2 >nul & rmdir /s /q \\\"" + targetDir + "\\\"\"\r\n"
            );

            BeginInvoke((Action)(() =>
            {
                statusLabel.Text = "Creating shortcuts and registering application...";
                progressBar.Value = 94;
            }));

            if (createStartMenu)
            {
                string smFolder = Path.Combine(
                    Environment.GetFolderPath(Environment.SpecialFolder.Programs),
                    "GROOV"
                );
                Directory.CreateDirectory(smFolder);
                CreateShortcut(Path.Combine(smFolder, "GROOV.lnk"), installedExePath, targetDir, icoPath, "GROOV Desktop Music Player");
            }

            if (createDesktop)
            {
                string desktop = Environment.GetFolderPath(Environment.SpecialFolder.DesktopDirectory);
                CreateShortcut(Path.Combine(desktop, "GROOV.lnk"), installedExePath, targetDir, icoPath, "GROOV Desktop Music Player");
            }

            using (RegistryKey key = Registry.CurrentUser.CreateSubKey(
                @"Software\Microsoft\Windows\CurrentVersion\Uninstall\GroovMusicPlayer"))
            {
                if (key != null)
                {
                    key.SetValue("DisplayName", "GROOV Music Player");
                    key.SetValue("DisplayVersion", "1.0.0");
                    key.SetValue("Publisher", "GROOV Audio");
                    key.SetValue("DisplayIcon", installedExePath);
                    key.SetValue("InstallLocation", targetDir);
                    key.SetValue("UninstallString", "\"" + uninstallBat + "\"");
                    key.SetValue("NoModify", 1, RegistryValueKind.DWord);
                    key.SetValue("NoRepair", 1, RegistryValueKind.DWord);
                }
            }
        }

        private static void CreateShortcut(string shortcutPath, string targetPath, string workingDir, string iconPath, string description)
        {
            Type shellType = Type.GetTypeFromProgID("WScript.Shell");
            if (shellType == null) return;
            object shell = Activator.CreateInstance(shellType);
            try
            {
                object shortcut = shellType.InvokeMember("CreateShortcut", BindingFlags.InvokeMethod, null, shell, new object[] { shortcutPath });
                Type scType = shortcut.GetType();
                scType.InvokeMember("TargetPath", BindingFlags.SetProperty, null, shortcut, new object[] { targetPath });
                scType.InvokeMember("WorkingDirectory", BindingFlags.SetProperty, null, shortcut, new object[] { workingDir });
                scType.InvokeMember("IconLocation", BindingFlags.SetProperty, null, shortcut, new object[] { iconPath });
                scType.InvokeMember("Description", BindingFlags.SetProperty, null, shortcut, new object[] { description });
                scType.InvokeMember("Save", BindingFlags.InvokeMethod, null, shortcut, null);
            }
            finally
            {
                Marshal.FinalReleaseComObject(shell);
            }
        }
    }
}
