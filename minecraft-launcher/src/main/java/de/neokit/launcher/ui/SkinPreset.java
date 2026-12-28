package de.neokit.launcher.ui;

import java.awt.Color;

public class SkinPreset {
    public enum ModelType { CLASSIC, SLIM }

    private String id;
    private String name;
    private String description;
    private String textureUrl;
    private Color previewColor;
    private boolean builtIn;
    private ModelType modelType;

    public SkinPreset() {
        this.modelType = ModelType.CLASSIC;
    }

    public SkinPreset(String id, String name, String description, String textureUrl, Color previewColor, boolean builtIn) {
        this(id, name, description, textureUrl, previewColor, builtIn, ModelType.CLASSIC);
    }

    public SkinPreset(String id, String name, String description, String textureUrl, Color previewColor, boolean builtIn, ModelType modelType) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.textureUrl = textureUrl;
        this.previewColor = previewColor;
        this.builtIn = builtIn;
        this.modelType = modelType;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getTextureUrl() { return textureUrl; }
    public Color getPreviewColor() { return previewColor; }
    public boolean isBuiltIn() { return builtIn; }
    public ModelType getModelType() { return modelType; }
    public boolean isSlim() { return modelType == ModelType.SLIM; }

    public void setModelType(ModelType modelType) { this.modelType = modelType; }
}
