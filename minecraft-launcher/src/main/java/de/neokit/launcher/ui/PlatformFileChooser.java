package de.neokit.launcher.ui;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.FileDialog;
import java.awt.Frame;
import java.awt.Window;
import java.io.File;
import java.io.FilenameFilter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class PlatformFileChooser {
    private static final String SYSTEM_CHOOSER = "System file picker";
    private static final String INTEGRATED_CHOOSER = "Integrated NeoKit file picker";
    private static final String CANCEL = "Cancel";

    private PlatformFileChooser() {
    }

    public static File chooseFile(Component parent, String title, FileNameExtensionFilter filter, File initialFile) {
        return choose(parent, title, false, JFileChooser.FILES_ONLY, filter, initialFile);
    }

    public static File chooseDirectory(Component parent, String title, File initialDirectory) {
        return choose(parent, title, true, JFileChooser.DIRECTORIES_ONLY, null, initialDirectory);
    }

    private static File choose(Component parent, String title, boolean directorySelection, int chooserMode,
                               FileNameExtensionFilter filter, File initialFile) {
        Object[] options = {SYSTEM_CHOOSER, INTEGRATED_CHOOSER, CANCEL};
        int selection = JOptionPane.showOptionDialog(parent,
                "Choose which file picker to use.",
                "File Picker",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                options,
                SYSTEM_CHOOSER);
        if (selection == 0) {
            return directorySelection
                    ? chooseWithSystemDirectoryDialog(parent, title, initialFile)
                    : chooseWithSystemDialog(parent, title, FileDialog.LOAD, filter, initialFile);
        }
        if (selection == 1) {
            return chooseWithIntegratedDialog(parent, title, chooserMode, filter, initialFile);
        }
        return null;
    }

    private static File chooseWithSystemDialog(Component parent, String title, int mode,
                                               FileNameExtensionFilter filter, File initialFile) {
        Window owner = parent instanceof Window window ? window : SwingUtilities.getWindowAncestor(parent);
        FileDialog dialog;
        if (owner instanceof Dialog ownerDialog) {
            dialog = new FileDialog(ownerDialog, title, mode);
        } else {
            dialog = new FileDialog(owner instanceof Frame ownerFrame ? ownerFrame : null, title, mode);
        }
        if (initialFile != null) {
            File directory = initialFile.isDirectory() ? initialFile : initialFile.getParentFile();
            if (directory != null) {
                dialog.setDirectory(directory.getAbsolutePath());
            }
            if (!initialFile.isDirectory()) {
                dialog.setFile(initialFile.getName());
            }
        }
        if (filter != null) {
            dialog.setFilenameFilter(createFilenameFilter(filter));
        }
        dialog.setVisible(true);
        if (dialog.getFile() == null) {
            return null;
        }
        return new File(dialog.getDirectory(), dialog.getFile());
    }

    private static File chooseWithSystemDirectoryDialog(Component parent, String title, File initialDirectory) {
        String os = System.getProperty("os.name").toLowerCase(java.util.Locale.ROOT);
        try {
            String selectedPath;
            if (os.contains("win")) {
                selectedPath = chooseWindowsDirectory(title, initialDirectory);
            } else if (os.contains("mac")) {
                selectedPath = chooseMacDirectory(title);
            } else {
                selectedPath = chooseLinuxDirectory(title, initialDirectory);
            }
            return selectedPath == null || selectedPath.isBlank() ? null : new File(selectedPath);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(parent, e.getMessage(), "File Picker Error", JOptionPane.ERROR_MESSAGE);
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            JOptionPane.showMessageDialog(parent, "The system file picker was interrupted.", "File Picker Error",
                    JOptionPane.ERROR_MESSAGE);
            return null;
        }
    }

    private static String chooseWindowsDirectory(String title, File initialDirectory) throws IOException, InterruptedException {
        String description = escapePowerShellString(title);
        String initialPath = initialDirectory == null ? "" : escapePowerShellString(initialDirectory.getAbsolutePath());
        String script = "$ErrorActionPreference='Stop'; [Console]::OutputEncoding = New-Object System.Text.UTF8Encoding; "
                + "Add-Type -AssemblyName System.Windows.Forms; "
                + "$d=New-Object System.Windows.Forms.FolderBrowserDialog; "
                + "$d.Description='" + description + "'; "
                + (initialPath.isEmpty() ? "" : "$d.SelectedPath='" + initialPath + "'; ")
                + "if($d.ShowDialog() -eq [System.Windows.Forms.DialogResult]::OK){[Console]::Write($d.SelectedPath)}";
        return runCommand(List.of("powershell.exe", "-NoProfile", "-STA", "-Command", script), -1);
    }

    private static String chooseMacDirectory(String title) throws IOException, InterruptedException {
        String prompt = title.replace("\\", "\\\\").replace("\"", "\\\"");
        return runCommand(List.of("osascript", "-e",
                "POSIX path of (choose folder with prompt \"" + prompt + "\")"), 1);
    }

    private static String chooseLinuxDirectory(String title, File initialDirectory) throws IOException, InterruptedException {
        String initialPath = initialDirectory == null ? "" : initialDirectory.getAbsolutePath();
        if (isExecutableAvailable("zenity")) {
            List<String> command = new ArrayList<>(List.of("zenity", "--file-selection", "--directory", "--title=" + title));
            if (!initialPath.isEmpty()) {
                command.add("--filename=" + (initialPath.endsWith(File.separator) ? initialPath : initialPath + File.separator));
            }
            return runCommand(command, 1);
        }
        if (isExecutableAvailable("kdialog")) {
            return runCommand(List.of("kdialog", "--title", title, "--getexistingdirectory",
                    initialPath.isEmpty() ? System.getProperty("user.home") : initialPath), 1);
        }
        throw new IOException("No system directory picker is available (install zenity or kdialog).");
    }

    private static String runCommand(List<String> command, int cancelExitCode) throws IOException, InterruptedException {
        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
        int exitCode = process.waitFor();
        if (exitCode == 0) {
            return output;
        }
        if (exitCode == cancelExitCode) {
            return null;
        }
        throw new IOException("Could not open the system directory picker: " + output);
    }

    private static boolean isExecutableAvailable(String executable) {
        String path = System.getenv("PATH");
        if (path == null) {
            return false;
        }
        for (String directory : path.split(java.util.regex.Pattern.quote(File.pathSeparator))) {
            File candidate = new File(directory, executable);
            if (candidate.isFile() && candidate.canExecute()) {
                return true;
            }
        }
        return false;
    }

    private static String escapePowerShellString(String value) {
        return value.replace("'", "''");
    }

    private static File chooseWithIntegratedDialog(Component parent, String title, int mode,
                                                   FileNameExtensionFilter filter, File initialFile) {
        JFileChooser chooser = UIFactory.createThemedFileChooser(ThemeManager.getCurrentTheme());
        chooser.setDialogTitle(title);
        chooser.setFileSelectionMode(mode);
        if (filter != null) {
            chooser.setFileFilter(filter);
        }
        if (initialFile != null) {
            if (initialFile.isDirectory()) {
                chooser.setCurrentDirectory(initialFile);
            } else {
                chooser.setSelectedFile(initialFile);
            }
        }
        return chooser.showOpenDialog(parent) == JFileChooser.APPROVE_OPTION
                ? chooser.getSelectedFile()
                : null;
    }

    private static FilenameFilter createFilenameFilter(FileNameExtensionFilter filter) {
        String[] extensions = filter.getExtensions();
        return (directory, name) -> {
            for (String extension : extensions) {
                if (name.toLowerCase(java.util.Locale.ROOT).endsWith("." + extension.toLowerCase(java.util.Locale.ROOT))) {
                    return true;
                }
            }
            return false;
        };
    }
}
