package gilek.modularmonolith.ui;

import gilek.modularmonolith.config.ProjectConfig;
import gilek.modularmonolith.config.ModulePathResolver;

import com.intellij.codeInsight.daemon.DaemonCodeAnalyzer;
import com.intellij.ide.projectView.ProjectView;
import com.intellij.openapi.fileEditor.FileEditor;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.LocalFileSystem;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.openapi.vfs.VirtualFileManager;
import com.intellij.openapi.vfs.newvfs.BulkFileListener;
import com.intellij.openapi.vfs.newvfs.events.VFileEvent;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowId;
import com.intellij.openapi.wm.ToolWindowManager;
import com.intellij.ui.EditorNotificationProvider;
import com.intellij.ui.EditorNotifications;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.JComponent;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Function;

public final class ModuleBannerProvider implements EditorNotificationProvider, DumbAware {
    public ModuleBannerProvider(Project project) {
        String basePath = project.getBasePath();
        if (basePath == null) {
            return;
        }

        String configPath = basePath + "/" + ProjectConfig.FILE_NAME;
        project.getMessageBus().connect(project).subscribe(VirtualFileManager.VFS_CHANGES, new BulkFileListener() {
            @Override
            public void after(@NotNull List<? extends VFileEvent> events) {
                if (events.stream().anyMatch(event -> configPath.equals(event.getPath())
                        || event.getFile() != null && configPath.equals(event.getFile().getPath()))) {
                    EditorNotifications.getInstance(project).updateAllNotifications();
                    DaemonCodeAnalyzer.getInstance(project).restart("Modular Monolith configuration changed");
                    ImportToolWindowFactory.updateAvailability(project);
                }
            }
        });
        ImportToolWindowFactory.updateAvailability(project);
    }

    @Override
    public @Nullable Function<? super FileEditor, ? extends JComponent> collectNotificationData(
            @NotNull Project project,
            @NotNull VirtualFile file
    ) {
        ProjectConfig config = ProjectConfig.load(project.getBasePath());
        if (!config.isEnabled()) {
            return null;
        }

        String module = ModulePathResolver.findModule(project.getBasePath(), file.getPath(), config.moduleRoots());
        if (module == null) {
            return null;
        }

        Path contractPath = config.resolveContractPath(project.getBasePath(), module);
        VirtualFile contract = contractPath == null ? null : LocalFileSystem.getInstance().findFileByIoFile(contractPath.toFile());
        return editor -> {
            ModuleBanner panel = new ModuleBanner(editor, module, config.moduleColors().get(module));
            if (config.isSharedModule(module)) {
                panel.setToolTipText("Shared module - no API contract");
            } else if (contract != null && contract.isDirectory()) {
                panel.setToolTipText("Contracts directory: " + contractPath);
                panel.createActionLabel("Contracts", () -> {
                    if (project.isDisposed() || !contract.isValid() || !contract.isDirectory()) {
                        return;
                    }
                    ToolWindow toolWindow = ToolWindowManager.getInstance(project).getToolWindow(ToolWindowId.PROJECT_VIEW);
                    if (toolWindow != null) {
                        toolWindow.activate(() -> {
                            if (!project.isDisposed() && contract.isValid() && contract.isDirectory()) {
                                ProjectView.getInstance(project).selectCB(null, contract, true);
                            }
                        });
                    }
                });
            } else if (contractPath != null) {
                panel.setToolTipText("Contracts not found: " + contractPath);
            }
            return panel;
        };
    }
}
