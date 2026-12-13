package gilek.modularmonolith.ui;

import com.intellij.icons.AllIcons;
import com.intellij.openapi.editor.colors.EditorColorsManager;
import com.intellij.openapi.editor.colors.EditorColorsScheme;
import com.intellij.openapi.fileEditor.FileEditor;
import com.intellij.openapi.fileEditor.TextEditor;
import com.intellij.ui.EditorNotificationPanel;

import java.awt.Color;
import java.awt.Graphics;

final class ModuleBanner extends EditorNotificationPanel {
    private static final long serialVersionUID = 1L;

    private final String module;
    private final Color overrideColor;
    private final transient FileEditor fileEditor;

    ModuleBanner(FileEditor fileEditor, String module, Color overrideColor) {
        super(fileEditor);
        this.fileEditor = fileEditor;
        this.module = module;
        this.overrideColor = overrideColor;
        setText(module);
        icon(AllIcons.Nodes.Module);
    }

    @Override
    public Color getBackground() {
        if (module == null) {
            return super.getBackground();
        }

        EditorColorsScheme scheme = getEditorScheme();
        return ModuleColors.backgroundForModule(module, scheme.getDefaultBackground(), scheme.getDefaultForeground(), overrideColor);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        if (module != null) {
            myTextLabel.setForeground(ModuleColors.readableForeground(getBackground(), getEditorScheme().getDefaultForeground()));
        }
        super.paintComponent(graphics);
    }

    private EditorColorsScheme getEditorScheme() {
        return fileEditor instanceof TextEditor textEditor
                ? textEditor.getEditor().getColorsScheme()
                : EditorColorsManager.getInstance().getGlobalScheme();
    }
}
