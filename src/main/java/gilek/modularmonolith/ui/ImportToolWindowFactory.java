package gilek.modularmonolith.ui;

import gilek.modularmonolith.config.ProjectConfig;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ModalityState;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowFactory;
import com.intellij.openapi.wm.ToolWindowManager;
import com.intellij.ui.content.Content;
import org.jetbrains.annotations.NotNull;

public final class ImportToolWindowFactory implements ToolWindowFactory, DumbAware {
    static final String ID = "Modular Monolith";

    @Override
    public boolean shouldBeAvailable(@NotNull Project project) {
        return ProjectConfig.load(project.getBasePath()).isEnabled();
    }

    @Override
    public void createToolWindowContent(@NotNull Project project, @NotNull ToolWindow toolWindow) {
        ImportViolationsPanel panel = new ImportViolationsPanel(project);
        Content content = toolWindow.getContentManager().getFactory().createContent(panel, "Module errors", false);
        content.setDisposer(panel);
        content.setPreferredFocusableComponent(panel.preferredFocusComponent());
        toolWindow.getContentManager().addContent(content);
        panel.refresh();
    }

    static void updateAvailability(Project project) {
        ApplicationManager.getApplication().invokeLater(() -> {
            if (project.isDisposed()) {
                return;
            }
            ToolWindow toolWindow = ToolWindowManager.getInstance(project).getToolWindow(ID);
            if (toolWindow != null) {
                toolWindow.setAvailable(ProjectConfig.load(project.getBasePath()).isEnabled());
            }
        }, ModalityState.any());
    }
}
