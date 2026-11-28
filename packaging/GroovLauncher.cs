using System;
using System.Diagnostics;
using System.IO;
using System.Windows.Forms;

namespace GroovLauncher
{
    internal static class Program
    {
        [STAThread]
        private static void Main()
        {
            string baseDir = AppDomain.CurrentDomain.BaseDirectory;
            string jarPath = Path.Combine(baseDir, "app", "groov-music-player-1.0.0.jar");
            if (!File.Exists(jarPath))
            {
                jarPath = Path.Combine(baseDir, "groov-music-player-1.0.0.jar");
            }
            if (!File.Exists(jarPath))
            {
                MessageBox.Show("Could not find GROOV application JAR in:\n" + baseDir,
                    "GROOV Error", MessageBoxButtons.OK, MessageBoxIcon.Error);
                return;
            }

            string javaw = FindJavaw();
            if (javaw == null)
            {
                MessageBox.Show("Java Runtime (Java 17/21+) was not found on this PC.\nPlease install Java or use the full GROOV-Setup-1.0.0.exe installer.",
                    "Java Not Found", MessageBoxButtons.OK, MessageBoxIcon.Warning);
                return;
            }

            Process.Start(new ProcessStartInfo
            {
                FileName = javaw,
                Arguments = "-jar \"" + jarPath + "\"",
                WorkingDirectory = baseDir,
                UseShellExecute = false,
                CreateNoWindow = true
            });
        }

        private static string FindJavaw()
        {
            string javaHome = Environment.GetEnvironmentVariable("JAVA_HOME");
            if (!string.IsNullOrEmpty(javaHome))
            {
                string candidate = Path.Combine(javaHome, "bin", "javaw.exe");
                if (File.Exists(candidate)) return candidate;
            }

            string pathEnv = Environment.GetEnvironmentVariable("PATH") ?? "";
            foreach (string dir in pathEnv.Split(';'))
            {
                if (string.IsNullOrWhiteSpace(dir)) continue;
                try
                {
                    string candidate = Path.Combine(dir.Trim(), "javaw.exe");
                    if (File.Exists(candidate)) return candidate;
                }
                catch { }
            }

            string[] roots =
            {
                Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles), "Eclipse Adoptium"),
                Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles), "Java"),
                Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "Programs", "Eclipse Adoptium")
            };
            foreach (string root in roots)
            {
                if (!Directory.Exists(root)) continue;
                foreach (string sub in Directory.GetDirectories(root))
                {
                    string candidate = Path.Combine(sub, "bin", "javaw.exe");
                    if (File.Exists(candidate)) return candidate;
                }
            }
            return null;
        }
    }
}
