package gilek.modularmonolith.ui;

import gilek.modularmonolith.report.ImportViolation;
import gilek.modularmonolith.report.ImportReport;
import gilek.modularmonolith.report.ImportScanner;
import gilek.modularmonolith.report.TextReportExporter;

import com.intellij.icons.AllIcons;
import com.intellij.openapi.Disposable;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ModalityState;
import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.fileChooser.FileChooserFactory;
import com.intellij.openapi.fileChooser.FileSaverDescriptor;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.fileEditor.FileEditorOpenRequest;
import com.intellij.openapi.fileEditor.OpenFileDescriptor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.vfs.LocalFileSystem;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.openapi.vfs.VirtualFileWrapper;
import com.intellij.ui.components.JBList;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.util.concurrency.AppExecutorUtil;
import com.intellij.util.ui.JBUI;
import org.jetbrains.concurrency.CancellablePromise;

import javax.swing.AbstractAction;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

final class ImportViolationsPanel extends JPanel implements Disposable {
    private static final long serialVersionUID = 1L;
    private final transient Project project;
    private final DefaultListModel<ImportViolation> model = new DefaultListModel<>();
    private final JBList<ImportViolation> results = new JBList<>(model);
    private final JButton refreshButton = new JButton("Refresh");
    private final JButton exportButton = new JButton("Export TXT");
    private transient ImportReport currentReport;
    private boolean exporting;
    private final JLabel status = new JLabel("Ready");
    private transient CancellablePromise<ImportReport> pendingScan;
    private volatile boolean disposed;
    private long generation;

    ImportViolationsPanel(Project project) {
        super(new BorderLayout(0, JBUI.scale(8)));
        this.project = project;
        setBorder(JBUI.Borders.empty(8));
        JPanel toolbar = new JPanel(new BorderLayout(JBUI.scale(8), 0));
        toolbar.add(status, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, JBUI.scale(4), 0));
        buttons.add(exportButton);
        buttons.add(refreshButton);
        exportButton.setEnabled(false);
        toolbar.add(buttons, BorderLayout.EAST);
        add(toolbar, BorderLayout.NORTH);
        add(new JBScrollPane(results), BorderLayout.CENTER);
        results.getEmptyText().setText("Press Refresh to scan module imports");
        results.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focused) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focused);
                if (value instanceof ImportViolation problem) {
                    label.setText(problem.renderHtml());
                    label.setIcon(AllIcons.General.Error);
                    label.setBorder(JBUI.Borders.empty(5, 8));
                }
                return label;
            }
        });
        results.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() != 1 || event.getButton() != MouseEvent.BUTTON1) {
                    return;
                }
                int index = results.locationToIndex(event.getPoint());
                Rectangle bounds = index < 0 ? null : results.getCellBounds(index, index);
                if (bounds != null && bounds.contains(event.getPoint())) {
                    navigate(model.getElementAt(index));
                }
            }
        });
        results.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "openModuleImport");
        results.getActionMap().put("openModuleImport", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                ImportViolation selected = results.getSelectedValue();
                if (selected != null) {
                    navigate(selected);
                }
            }
        });
        refreshButton.addActionListener(event -> refresh());
        exportButton.addActionListener(event -> exportReport());
    }

    void refresh() {
        if (disposed || project.isDisposed() || exporting) {
            return;
        }
        long request = ++generation;
        if (pendingScan != null) {
            pendingScan.cancel();
        }
        model.clear();
        currentReport = null;
        exportButton.setEnabled(false);
        results.getEmptyText().setText("Scanning module imports");
        status.setText("Waiting for indexing / scanning imports…");
        status.setToolTipText(null);
        refreshButton.setEnabled(false);
        pendingScan = ReadAction.nonBlocking(() -> ImportScanner.scan(project))
                .inSmartMode(project)
                .withDocumentsCommitted(project)
                .expireWith(this)
                .finishOnUiThread(ModalityState.any(), report -> {
                    if (disposed || project.isDisposed() || request != generation) {
                        return;
                    }
                    currentReport = report;
                    exportButton.setEnabled(report.notice() == null);
                    model.addAll(report.problems());
                    results.getEmptyText().setText(report.notice() == null ? "No forbidden module imports found" : "Validation is inactive");
                    status.setText(report.summary());
                    refreshButton.setEnabled(true);
                    pendingScan = null;
                })
                .submit(AppExecutorUtil.getAppExecutorService());
        pendingScan.onError(error -> ApplicationManager.getApplication().invokeLater(() -> {
            if (disposed || project.isDisposed() || request != generation) {
                return;
            }
            String message = error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
            currentReport = null;
            exportButton.setEnabled(false);
            status.setText("Scan failed: " + message);
            results.getEmptyText().setText("Unable to scan module imports");
            refreshButton.setEnabled(true);
            pendingScan = null;
        }, ModalityState.any()));
    }

    private void exportReport() {
        ImportReport report = currentReport;
        if (disposed || project.isDisposed() || exporting || report == null || report.notice() != null) {
            return;
        }
        FileSaverDescriptor descriptor = new FileSaverDescriptor("Export module errors", "Save results as a UTF-8 text file", "txt");
        VirtualFileWrapper selected = FileChooserFactory.getInstance().createSaveFileDialog(descriptor, project).save("modular-monolith-errors.txt");
        if (selected == null) {
            return;
        }
        Path target = selected.getFile().toPath();
        boolean overwrite = Files.exists(target);
        if (overwrite && Messages.showYesNoDialog(project, "A file already exists at " + target + ". Replace it?",
                "Replace report", Messages.getWarningIcon()) != Messages.YES) {
            return;
        }
        exporting = true;
        exportButton.setEnabled(false);
        refreshButton.setEnabled(false);
        status.setText("Exporting TXT…");
        AppExecutorUtil.getAppExecutorService().execute(() -> {
            String error = null;
            try {
                TextReportExporter.write(report, target, overwrite);
            } catch (IOException | SecurityException exception) {
                error = exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage();
            }
            String failure = error;
            ApplicationManager.getApplication().invokeLater(() -> {
                if (disposed || project.isDisposed()) {
                    return;
                }
                exporting = false;
                refreshButton.setEnabled(true);
                exportButton.setEnabled(currentReport != null && currentReport.notice() == null);
                status.setText(failure == null ? "Exported " + target.getFileName() + " • " + report.summary() : "Export failed: " + failure);
                status.setToolTipText(failure == null ? target.toString() : failure);
            }, ModalityState.any());
        });
    }

    private void navigate(ImportViolation problem) {
        if (disposed || project.isDisposed()) {
            return;
        }
        VirtualFile file = LocalFileSystem.getInstance().findFileByPath(problem.filePath());
        if (file != null && file.isValid() && !file.isDirectory()) {
            FileEditorManager.getInstance(project).requestOpenTextEditor(
                    new OpenFileDescriptor(project, file, problem.offset()), FileEditorOpenRequest.withFocus(true)
            );
        }
    }

    JBList<ImportViolation> preferredFocusComponent() {
        return results;
    }

    @Override
    public void dispose() {
        disposed = true;
        generation++;
        if (pendingScan != null) {
            pendingScan.cancel();
        }
    }
}
