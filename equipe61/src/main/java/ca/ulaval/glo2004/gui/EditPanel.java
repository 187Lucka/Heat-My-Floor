package ca.ulaval.glo2004.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;

import ca.ulaval.glo2004.domain.IFurnitureReadOnly;
import ca.ulaval.glo2004.domain.IHeatingElementReadOnly;
import ca.ulaval.glo2004.utils.FurnitureType;
import ca.ulaval.glo2004.utils.ImperialUtils;

public class EditPanel extends JPanel {

    private MainWindow mainWindow;

    // Components for creating furniture
    private JComboBox<String> typeComboBox;
    private JTextField widthField;
    private JTextField lengthField;
    private JTextField posXField;
    private JTextField posYField;
    private JButton createButton;
    private JButton editButton;
    private JButton deleteButton;

    // Champs pour le drain
    private JTextField drainLocalXField;
    private JTextField drainLocalYField;
    private JTextField drainDiameterField;
    private JButton editDrainButton;
    private JLabel drainInfoLabel;

    // Components for modifying the room
    private JTextField furnitureWidthField;
    private JTextField furnitureHeightField;
    private JButton editFurnitureButton;

    // Labels to display information
    private JLabel selectedFurnitureLabel;
    private JLabel infoLabel;
    private JLabel furnitureErrorLabel;
    private JLabel heatingErrorLabel;

    // Section pour les éléments chauffants
    private JTextField heatingWidthField;
    private JTextField heatingLengthField;
    private JTextField heatingPosXField;
    private JTextField heatingPosYField;
    private JButton createHeatingButton;
    private JButton editHeatingButton;
    private JButton deleteHeatingButton;

    // Section pour la membrane / fil chauffant
    private JTextField membraneSpacingField;
    private JTextField heatingWireLengthField;

    private JButton toggleRoomModeButton;
    private JButton editIrregularRoomButton;
    private JPanel rectangularRoomOptionsPanel;
    private JPanel irregularRoomOptionsPanel;
    private JLabel dimensionsLabel;
    private JLabel roomWidthLabel;
    private JLabel roomHeightLabel;

    // Section pour le thermostat
    private JComboBox<String> thermostatWallComboBox;
    private JTextField thermostatDistanceField;
    private JButton addThermostatButton;
    private JButton deleteThermostatButton;
    private JLabel thermostatInfoLabel;

    // Section pour la membrane / fil chauffant
    private JButton manualHeatingWireButton;
    private JButton generateHeatingWireButton;
    private JButton resetHeatingWireButton;
    private JButton exitHeatingWireEditModeButton;

    // Section pour les murs (pièces irrégulières)
    private JComboBox<String> wallSelectorComboBox;
    private JTextField wallLengthField;
    private JButton updateWallLengthButton;
    private JLabel wallInfoLabel;

    // Onglets
    private JTabbedPane tabbedPane;

    public EditPanel(MainWindow mainWindow) {
        this.mainWindow = mainWindow;
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        initComponents();
    }

    private void initComponents() {
        tabbedPane = new JTabbedPane();
        
        JPanel infoPanel = createInfoPanel();
        tabbedPane.addTab("Informations", infoPanel);
        
        JPanel furniturePanel = createFurniturePanel();
        tabbedPane.addTab("Meubles", furniturePanel);
        
        JPanel heatingPanel = createHeatingPanel();
        tabbedPane.addTab("Chauffage", heatingPanel);
        
        JPanel thermostatPanel = createThermostatPanel();
        tabbedPane.addTab("Thermostat", thermostatPanel);
        
        JPanel roomPanel = createRoomPanel();
        tabbedPane.addTab("Pièce", roomPanel);
        
        JPanel wallPanel = createWallPanel();
        tabbedPane.addTab("Murs", wallPanel);
        
        add(tabbedPane, BorderLayout.CENTER);
    }

    private JPanel createInfoPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        JLabel titleLabel = new JLabel("Panneau d'édition");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 16));
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(titleLabel);
        panel.add(Box.createVerticalStrut(10));

        selectedFurnitureLabel = new JLabel("Aucun élément sélectionné");
        selectedFurnitureLabel.setFont(new Font("Arial", Font.ITALIC, 12));
        selectedFurnitureLabel.setForeground(Color.GRAY);
        selectedFurnitureLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(selectedFurnitureLabel);

        infoLabel = new JLabel(" ");
        infoLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(infoLabel);
        
        panel.add(Box.createVerticalGlue());
        return panel;
    }

    private JPanel createFurniturePanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel titleLabel = new JLabel("Gestion des meubles");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 14));
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(titleLabel);
        panel.add(Box.createVerticalStrut(15));

        JLabel typeLabel = new JLabel("Type de meuble:");
        typeLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(typeLabel);

        String[] types = new String[FurnitureType.values().length];
        for (int i = 0; i < FurnitureType.values().length; i++)
            types[i] = FurnitureType.values()[i].name();
        typeComboBox = new JComboBox<>(types);
        typeComboBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
        typeComboBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(typeComboBox);
        panel.add(Box.createVerticalStrut(10));

        JLabel widthLabel = new JLabel("Largeur (pouces):");
        widthLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(widthLabel);
        widthField = new JTextField("100");
        widthField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
        widthField.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(widthField);
        panel.add(Box.createVerticalStrut(10));

        JLabel lengthLabel = new JLabel("Longueur (pouces):");
        lengthLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(lengthLabel);
        lengthField = new JTextField("80");
        lengthField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
        lengthField.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(lengthField);
        panel.add(Box.createVerticalStrut(10));

        JLabel posXLabel = new JLabel("Position X (pouces):");
        posXLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(posXLabel);

        posXField = new JTextField("50");
        posXField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
        posXField.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(posXField);
        JLabel posXHint = new JLabel(
            "<html><span style='font-size:8px;color:gray;'>"
            + "Formats acceptés : 45, 45 pouce, 45.5, 3' 6\", 3' 6 1/4\", 1/2\", 6 3/8\"..."
            + "</span></html>"
        );
        posXHint.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(posXHint);
        panel.add(Box.createVerticalStrut(10));

        JLabel posYLabel = new JLabel("Position Y (pouces):");
        posYLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(posYLabel);
        posYField = new JTextField("50");
        posYField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
        posYField.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(posYField);
        JLabel posYHint = new JLabel(
            "<html><span style='font-size:8px;color:gray;'>"
            + "Formats acceptés : 45, 45 pouce, 45.5, 3' 6\", 3' 6 1/4\", 1/2\", 6 3/8\"..."
            + "</span></html>"
        );
        posYHint.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(posYHint);

        panel.add(Box.createVerticalStrut(20));

        createButton = new JButton("Créer le meuble");
        createButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        createButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        createButton.addActionListener(e -> createFurniture());
        panel.add(createButton);
        panel.add(Box.createVerticalStrut(10));
        
        editButton = new JButton("Modifier le meuble");
        editButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        editButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        editButton.setEnabled(false);
        editButton.addActionListener(e -> modifierMeuble());
        panel.add(editButton);
        panel.add(Box.createVerticalStrut(10));

        deleteButton = new JButton("Supprimer le meuble");
        deleteButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        deleteButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        deleteButton.setEnabled(false);
        deleteButton.addActionListener(e -> deleteFurniture());
        panel.add(deleteButton);
        panel.add(Box.createVerticalStrut(15));

        // Label d'erreur pour les meubles
        furnitureErrorLabel = new JLabel(" ");
        furnitureErrorLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        furnitureErrorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(furnitureErrorLabel);

        panel.add(Box.createVerticalStrut(20));
        
        // Section drain
        JLabel drainSectionLabel = new JLabel("Position du drain (locale au meuble)");
        drainSectionLabel.setFont(new Font("Arial", Font.BOLD, 12));
        drainSectionLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(drainSectionLabel);
        panel.add(Box.createVerticalStrut(10));
        
        drainInfoLabel = new JLabel("<html><i>Seulement pour meubles avec drain</i></html>");
        drainInfoLabel.setFont(new Font("Arial", Font.ITALIC, 10));
        drainInfoLabel.setForeground(Color.GRAY);
        drainInfoLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(drainInfoLabel);
        panel.add(Box.createVerticalStrut(10));
        
        JLabel drainXLabel = new JLabel("Drain X local (pouces):");
        drainXLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(drainXLabel);
        drainLocalXField = new JTextField("0");
        drainLocalXField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
        drainLocalXField.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(drainLocalXField);
        panel.add(Box.createVerticalStrut(10));
        
        JLabel drainYLabel = new JLabel("Drain Y local (pouces):");
        drainYLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(drainYLabel);
        drainLocalYField = new JTextField("0");
        drainLocalYField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
        drainLocalYField.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(drainLocalYField);
        panel.add(Box.createVerticalStrut(10));
        
        JLabel drainDiameterLabel = new JLabel("Diamètre du drain (pouces):");
        drainDiameterLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(drainDiameterLabel);
        drainDiameterField = new JTextField("2");
        drainDiameterField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
        drainDiameterField.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(drainDiameterField);
        panel.add(Box.createVerticalStrut(10));
        
        editDrainButton = new JButton("Modifier drain");
        editDrainButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        editDrainButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        editDrainButton.setEnabled(false);
        editDrainButton.addActionListener(e -> modifierDrainPosition());
        panel.add(editDrainButton);

        panel.add(Box.createVerticalGlue());
        return panel;
    }

    private JPanel createHeatingPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel titleLabel = new JLabel("Éléments chauffants");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 14));
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(titleLabel);
        panel.add(Box.createVerticalStrut(10));
        
        JLabel infoText = new JLabel("<html><i>L'élément sera placé contre le mur sélectionné</i></html>");
        infoText.setFont(new Font("Arial", Font.ITALIC, 11));
        infoText.setForeground(Color.DARK_GRAY);
        infoText.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(infoText);
        panel.add(Box.createVerticalStrut(15));

        // Section : Sélection du mur
        JLabel heatingWidthLabel = new JLabel("Largeur (pouces) :");
        heatingWidthLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(heatingWidthLabel);
        heatingWidthField = new JTextField("50");
        heatingWidthField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
        heatingWidthField.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(heatingWidthField);
        panel.add(Box.createVerticalStrut(10));

        JLabel heatingLengthLabel = new JLabel("Profondeur (pouces) :");
        heatingLengthLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(heatingLengthLabel);
        heatingLengthField = new JTextField("50");
        heatingLengthField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
        heatingLengthField.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(heatingLengthField);
        panel.add(Box.createVerticalStrut(10));

        JLabel heatingPosXLabel = new JLabel("Position X (pouces) :");
        heatingPosXLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(heatingPosXLabel);
        heatingPosXField = new JTextField("0");
        heatingPosXField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
        heatingPosXField.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(heatingPosXField);
        JLabel heatingPosXHint = new JLabel(
            "<html><span style='font-size:8px;color:gray;'>"
            + "Position X dans la pièce (coin inférieur gauche)"
            + "</span></html>"
        );
        heatingPosXHint.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(heatingPosXHint);
        panel.add(Box.createVerticalStrut(10));

        JLabel heatingPosYLabel = new JLabel("Position Y (pouces) :");
        heatingPosYLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(heatingPosYLabel);
        heatingPosYField = new JTextField("0");
        heatingPosYField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
        heatingPosYField.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(heatingPosYField);
        JLabel heatingPosYHint = new JLabel(
            "<html><span style='font-size:8px;color:gray;'>"
            + "Position Y dans la pièce (coin inférieur gauche)"
            + "</span></html>"
        );
        heatingPosYHint.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(heatingPosYHint);
        panel.add(Box.createVerticalStrut(20));

        createHeatingButton = new JButton("Créer élément chauffant");
        createHeatingButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        createHeatingButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        createHeatingButton.addActionListener(e -> createHeatingElement());
        panel.add(createHeatingButton);
        panel.add(Box.createVerticalStrut(10));

        editHeatingButton = new JButton("Modifier l'élément");
        editHeatingButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        editHeatingButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        editHeatingButton.setEnabled(false);
        editHeatingButton.addActionListener(e -> modifierHeatingElement());
        panel.add(editHeatingButton);
        panel.add(Box.createVerticalStrut(10));
        deleteHeatingButton = new JButton("Supprimer l'élément");
        deleteHeatingButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        deleteHeatingButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        deleteHeatingButton.setEnabled(false);
        deleteHeatingButton.addActionListener(e -> deleteHeatingElement());
        panel.add(deleteHeatingButton);
        panel.add(Box.createVerticalStrut(15));

        // Label d'erreur pour les éléments chauffants
        heatingErrorLabel = new JLabel(" ");
        heatingErrorLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        heatingErrorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(heatingErrorLabel);

        panel.add(Box.createVerticalStrut(20));

        // ======================= Membrane / fil chauffant =======================
        JLabel membraneTitle = new JLabel("Membrane / fil chauffant");
        membraneTitle.setFont(new Font("Arial", Font.BOLD, 13));
        membraneTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(membraneTitle);
        panel.add(Box.createVerticalStrut(10));

        // Espacement de la membrane
        JLabel spacingLabel = new JLabel("Espacement des intersections :");
        spacingLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(spacingLabel);

        membraneSpacingField = new JTextField("3 1/2\"");
        membraneSpacingField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
        membraneSpacingField.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(membraneSpacingField);
        JLabel spacingHint = new JLabel(
            "<html><span style='font-size:8px;color:gray;'>"
            + "Formats acceptés : 45, 45 pouce, 45.5, 3' 6\", 3' 6 1/4\", 1/2\", 6 3/8\"..."
            + "</span></html>"
        );
        spacingHint.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(spacingHint);
        panel.add(Box.createVerticalStrut(10));

        // Longueur du fil chauffant
        JLabel wireLengthLabel = new JLabel("Longueur du fil chauffant :");
        wireLengthLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(wireLengthLabel);

        heatingWireLengthField = new JTextField("50'");
        heatingWireLengthField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
        heatingWireLengthField.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(heatingWireLengthField);
        JLabel wireLengthHint = new JLabel(
            "<html><span style='font-size:8px;color:gray;'>"
            + "En pieds/pouces : 50, 50\", 4' 2\", 3' 6 1/4\", 6 3/8\"..."
            + "</span></html>"
        );
        wireLengthHint.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(wireLengthHint);
        panel.add(Box.createVerticalStrut(10));

        // Boutons d'action
        manualHeatingWireButton = new JButton("Éditer le fil chauffant manuellement");
        manualHeatingWireButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        manualHeatingWireButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        manualHeatingWireButton.addActionListener(e -> editHeatingWireManually());
        panel.add(manualHeatingWireButton);
        panel.add(Box.createVerticalStrut(5));

        generateHeatingWireButton = new JButton("Générer le fil chauffant");
        generateHeatingWireButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        generateHeatingWireButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        generateHeatingWireButton.addActionListener(e -> generateHeatingWire());
        panel.add(generateHeatingWireButton);
        panel.add(Box.createVerticalStrut(5));

        heatingErrorLabel = new JLabel(" ");
        heatingErrorLabel.setForeground(Color.RED);
        heatingErrorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(Box.createVerticalStrut(5));
        panel.add(heatingErrorLabel);


        // Bouton Reset fil
        resetHeatingWireButton = new JButton("Réinitialiser le fil");
        resetHeatingWireButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        resetHeatingWireButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        resetHeatingWireButton.addActionListener(e -> resetHeatingWire());
        panel.add(resetHeatingWireButton);
        panel.add(Box.createVerticalStrut(5));

        // Bouton quitter mode édition
        exitHeatingWireEditModeButton = new JButton("Quitter le mode édition");
        exitHeatingWireEditModeButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        exitHeatingWireEditModeButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        exitHeatingWireEditModeButton.addActionListener(e -> exitHeatingWireEditMode());
        panel.add(exitHeatingWireEditModeButton);

        panel.add(Box.createVerticalGlue());
        return panel;

    }


    private JPanel createThermostatPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel titleLabel = new JLabel("Gestion du thermostat");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 14));
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(titleLabel);
        panel.add(Box.createVerticalStrut(15));

        thermostatInfoLabel = new JLabel("Aucun thermostat");
        thermostatInfoLabel.setFont(new Font("Arial", Font.ITALIC, 12));
        thermostatInfoLabel.setForeground(Color.GRAY);
        thermostatInfoLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(thermostatInfoLabel);
        panel.add(Box.createVerticalStrut(20));

        JLabel wallLabel = new JLabel("Mur:");
        wallLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(wallLabel);

        thermostatWallComboBox = new JComboBox<>();
        updateWallComboBox(); // Remplir dynamiquement selon le type de pièce
        thermostatWallComboBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
        thermostatWallComboBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(thermostatWallComboBox);
        panel.add(Box.createVerticalStrut(10));

        JLabel distanceLabel = new JLabel("Distance depuis le coin (pouces):");
        distanceLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(distanceLabel);

        thermostatDistanceField = new JTextField("60");
        thermostatDistanceField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
        thermostatDistanceField.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(thermostatDistanceField);
        panel.add(Box.createVerticalStrut(20));

        addThermostatButton = new JButton("Ajouter/Modifier thermostat");
        addThermostatButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 35));
        addThermostatButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        addThermostatButton.addActionListener(e -> addOrUpdateThermostat());
        panel.add(addThermostatButton);
        panel.add(Box.createVerticalStrut(10));

        deleteThermostatButton = new JButton("Supprimer thermostat");
        deleteThermostatButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 35));
        deleteThermostatButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        deleteThermostatButton.addActionListener(e -> deleteThermostat());
        panel.add(deleteThermostatButton);
        panel.add(Box.createVerticalStrut(20));

        JLabel infoText = new JLabel("<html><i>Le thermostat servira de point de départ<br>pour le fil du plancher chauffant.</i></html>");
        infoText.setFont(new Font("Arial", Font.PLAIN, 11));
        infoText.setForeground(Color.DARK_GRAY);
        infoText.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(infoText);

        panel.add(Box.createVerticalGlue());


        updateThermostatInfo();
        return panel;
    }

    private JPanel createRoomPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel titleLabel = new JLabel("Gestion de la pièce");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 14));
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(titleLabel);
        panel.add(Box.createVerticalStrut(15));

        // Bouton pour basculer entre régulier/irrégulier
        toggleRoomModeButton = new JButton("Basculer en Pièce Irrégulière");
        toggleRoomModeButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 35));
        toggleRoomModeButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        toggleRoomModeButton.addActionListener(e -> toggleIrregularRoomMode());
        panel.add(toggleRoomModeButton);
        panel.add(Box.createVerticalStrut(20));

        // ===== PANEL POUR PIÈCE RECTANGULAIRE =====
        rectangularRoomOptionsPanel = new JPanel();
        rectangularRoomOptionsPanel.setLayout(new BoxLayout(rectangularRoomOptionsPanel, BoxLayout.Y_AXIS));
        rectangularRoomOptionsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        dimensionsLabel = new JLabel("Dimensions (pièce rectangulaire):");
        dimensionsLabel.setFont(new Font("Arial", Font.BOLD, 12));
        dimensionsLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        rectangularRoomOptionsPanel.add(dimensionsLabel);
        rectangularRoomOptionsPanel.add(Box.createVerticalStrut(10));

        roomWidthLabel = new JLabel("Largeur de la pièce (pouces):");
        roomWidthLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        rectangularRoomOptionsPanel.add(roomWidthLabel);
        furnitureWidthField = new JTextField("400");
        furnitureWidthField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
        furnitureWidthField.setAlignmentX(Component.LEFT_ALIGNMENT);
        rectangularRoomOptionsPanel.add(furnitureWidthField);
        rectangularRoomOptionsPanel.add(Box.createVerticalStrut(10));

        roomHeightLabel = new JLabel("Hauteur de la pièce (pouces):");
        roomHeightLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        rectangularRoomOptionsPanel.add(roomHeightLabel);
        furnitureHeightField = new JTextField("300");
        furnitureHeightField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
        furnitureHeightField.setAlignmentX(Component.LEFT_ALIGNMENT);
        rectangularRoomOptionsPanel.add(furnitureHeightField);
        rectangularRoomOptionsPanel.add(Box.createVerticalStrut(20));

        editFurnitureButton = new JButton("Modifier la pièce");
        editFurnitureButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        editFurnitureButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        editFurnitureButton.addActionListener(e -> editRoom());
        rectangularRoomOptionsPanel.add(editFurnitureButton);

        panel.add(rectangularRoomOptionsPanel);

        // ===== PANEL POUR PIÈCE IRRÉGULIÈRE =====
        irregularRoomOptionsPanel = new JPanel();
        irregularRoomOptionsPanel.setLayout(new BoxLayout(irregularRoomOptionsPanel, BoxLayout.Y_AXIS));
        irregularRoomOptionsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel irregularLabel = new JLabel("Options pièce irrégulière:");
        irregularLabel.setFont(new Font("Arial", Font.BOLD, 12));
        irregularLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        irregularRoomOptionsPanel.add(irregularLabel);
        irregularRoomOptionsPanel.add(Box.createVerticalStrut(10));

        editIrregularRoomButton = new JButton("Modifier la Pièce");
        editIrregularRoomButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 35));
        editIrregularRoomButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        editIrregularRoomButton.addActionListener(e -> toggleIrregularEditMode());
        irregularRoomOptionsPanel.add(editIrregularRoomButton);
        irregularRoomOptionsPanel.add(Box.createVerticalStrut(10));

        JLabel instructionLabel = new JLabel("<html>Cliquez et déplacez les points<br/>du polygone pour modifier la forme.</html>");
        instructionLabel.setFont(new Font("Arial", Font.ITALIC, 11));
        instructionLabel.setForeground(Color.GRAY);
        instructionLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        irregularRoomOptionsPanel.add(instructionLabel);

        irregularRoomOptionsPanel.setVisible(false);
        panel.add(irregularRoomOptionsPanel);

        panel.add(Box.createVerticalGlue());
        return panel;
    }
    
    /**
     * Bascule entre le mode pièce rectangulaire et pièce irrégulière
     */
    private void toggleIrregularRoomMode() {
        boolean isCurrentlyIrregular = mainWindow.isRoomIrregular();
        
        if (isCurrentlyIrregular) {
            // Conversion en mode rectangulaire
            mainWindow.toggleIrregularRoomModeFromPanel();
            updateRoomModeUI();
            setInfoMessage("<html><font color='green'>Pièce convertie en mode rectangulaire.</font></html>");
        } else {
            // Activation du mode irrégulier
            mainWindow.toggleIrregularRoomModeFromPanel();
            updateRoomModeUI();
            setInfoMessage("<html>Mode Pièce Irrégulière activé. Cliquez sur 'Modifier la Pièce' pour éditer les points.</html>");
        }
    }

    /**
     * Active/désactive le mode édition pour pièce irrégulière
     */
    private void toggleIrregularEditMode() {
        if (mainWindow.isInIrregularRoomEditMode()) {
            mainWindow.finishIrregularRoomFromPanel();
        } else {
            mainWindow.toggleIrregularEditMode();
            updateEditButtonText();
        }
    }

    /**
     * Crée le panneau de gestion des murs (pour pièces irrégulières)
     */
    private JPanel createWallPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel titleLabel = new JLabel("Gestion des murs");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 14));
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(titleLabel);
        panel.add(Box.createVerticalStrut(10));

        JLabel infoLabel = new JLabel("<html><i>Pour les pièces irrégulières uniquement</i></html>");
        infoLabel.setFont(new Font("Arial", Font.ITALIC, 11));
        infoLabel.setForeground(Color.GRAY);
        infoLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(infoLabel);
        panel.add(Box.createVerticalStrut(15));

        // Sélecteur de mur
        JLabel wallLabel = new JLabel("Sélectionner un mur:");
        wallLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(wallLabel);
        
        wallSelectorComboBox = new JComboBox<>();
        wallSelectorComboBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
        wallSelectorComboBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        wallSelectorComboBox.addActionListener(e -> updateWallInfo());
        panel.add(wallSelectorComboBox);
        panel.add(Box.createVerticalStrut(15));

        // Champ de longueur
        JLabel lengthLabel = new JLabel("Longueur du mur (pouces):");
        lengthLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(lengthLabel);
        
        wallLengthField = new JTextField();
        wallLengthField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
        wallLengthField.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(wallLengthField);
        panel.add(Box.createVerticalStrut(15));

        // Bouton de mise à jour
        updateWallLengthButton = new JButton("Modifier la longueur");
        updateWallLengthButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        updateWallLengthButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        updateWallLengthButton.addActionListener(e -> updateWallLength());
        panel.add(updateWallLengthButton);
        panel.add(Box.createVerticalStrut(10));

        // Label d'info/erreur
        wallInfoLabel = new JLabel(" ");
        wallInfoLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(wallInfoLabel);

        panel.add(Box.createVerticalGlue());
        return panel;
    }

    /**
     * Met à jour l'interface en fonction du mode de la pièce
     */
    public void updateRoomModeUI() {
        boolean isIrregular = mainWindow.isRoomIrregular();
        
        // Mettre à jour le texte du bouton de basculement
        if (isIrregular) {
            toggleRoomModeButton.setText("Basculer en Pièce Rectangulaire");
        } else {
            toggleRoomModeButton.setText("Basculer en Pièce Irrégulière");
        }
        
        // Afficher/masquer les panels appropriés
        rectangularRoomOptionsPanel.setVisible(!isIrregular);
        irregularRoomOptionsPanel.setVisible(isIrregular);
        
        // Mettre à jour la liste des murs disponibles pour le thermostat
        updateWallComboBox();
        
        // Mettre à jour le sélecteur de murs dans l'onglet Murs
        updateWallSelector();
        
        updateEditButtonText();
        
        // Forcer le rafraîchissement
        revalidate();
        repaint();
    }

    /**
     * Met à jour le texte du bouton d'édition
     */
    private void updateEditButtonText() {
        if (mainWindow.isInIrregularRoomEditMode()) {
            editIrregularRoomButton.setText("✓ Terminer l'édition");
            editIrregularRoomButton.setBackground(new Color(76, 175, 80)); // Vert
        } else {
            editIrregularRoomButton.setText("Modifier la Pièce");
            editIrregularRoomButton.setBackground(null); // Couleur par défaut
        }
    }

    /**
     * Permet à MainWindow d'afficher un message d'information non modal dans le panneau d'édition.
     */
    public void setInfoMessage(String htmlMessage) {
        if (infoLabel != null) {
            infoLabel.setText(htmlMessage);
        }
    }
    
    private void createFurniture() {
        try {
            String type = (String) typeComboBox.getSelectedItem();

            float width  = ImperialUtils.parseToInches(widthField.getText());
            float length = ImperialUtils.parseToInches(lengthField.getText());
            float posX   = ImperialUtils.parseToInches(posXField.getText());
            float posY   = ImperialUtils.parseToInches(posYField.getText());

            if (width <= 0 || length <= 0) {
                furnitureErrorLabel.setText("<html><font color='red'>Erreur: Les dimensions doivent être positives!</font></html>");
                return;
            }

            float roomWidth  = mainWindow.getFurnitureWidth();
            float roomHeight = mainWindow.getFurnitureHeight();

            if (posX < 0 || posY < 0 || posX + width > roomWidth || posY + length > roomHeight) {
                furnitureErrorLabel.setText("<html><font color='red'>Erreur: Le meuble doit être entièrement dans la pièce!</font></html>");
                return;
            }

            boolean success = mainWindow.addFurniture(type, width, length, posX, posY);
            if (success) {
                furnitureErrorLabel.setText("<html><font color='green'>Meuble créé avec succès!</font></html>");
            } else {
                furnitureErrorLabel.setText("<html><font color='red'>Erreur: Impossible de créer le meuble à cet endroit!<br>Il entre en collision avec un autre meuble.</font></html>");
            }
        } catch (IllegalArgumentException ex) {
            furnitureErrorLabel.setText("<html><font color='red'>Erreur: format impérial invalide (ex: 4' 6 1/4\")</font></html>");
        }
    }

    private void modifierMeuble() {
        try {
            String type = (String) typeComboBox.getSelectedItem();
            float width = ImperialUtils.parseToInches(widthField.getText());
            float length = ImperialUtils.parseToInches(lengthField.getText());
            float posX = ImperialUtils.parseToInches(posXField.getText());
            float posY = ImperialUtils.parseToInches(posYField.getText());

            if (width <= 0 || length <= 0) {
                furnitureErrorLabel.setText("<html><font color='red'>Erreur: Les dimensions doivent être positives!</font></html>");
                return;
            }

            float roomWidth = mainWindow.getFurnitureWidth();
            float roomHeight = mainWindow.getFurnitureHeight();

            if (posX < 0 || posY < 0 || posX + width > roomWidth || posY + length > roomHeight) {
                furnitureErrorLabel.setText("<html><font color='red'>Erreur: Le meuble doit être entièrement dans la pièce!</font></html>");
                return;
            }

            int selectedFurnitureId = mainWindow.getSelectedFurnitureId();
            IFurnitureReadOnly currentFurniture = mainWindow.getFurnitureInfo(selectedFurnitureId);
            
            if (currentFurniture != null && !currentFurniture.getType().name().equals(type)) {
                mainWindow.updateFurnitureType(type);
            }

            mainWindow.editFurnitureSelect(width, length, posX, posY);
            
            furnitureErrorLabel.setText("<html><font color='green'>Meuble modifié avec succès!</font></html>");
            updateElementInfo();
        } catch (IllegalArgumentException ex) {
            furnitureErrorLabel.setText("<html><font color='red'>Erreur: format impérial invalide (ex: 4' 6 1/4\")</font></html>");
        }
    }

    private void deleteFurniture() {
        mainWindow.deleteFurnitureSelect();
        furnitureErrorLabel.setText("<html><font color='green'>Meuble supprimé avec succès!</font></html>");
        clearFields();
        editButton.setEnabled(false);
        deleteButton.setEnabled(false);
    }

    private void editRoom() {
        try {
            float widthInches = ImperialUtils.parseToInches(furnitureWidthField.getText());
            float heightInches = ImperialUtils.parseToInches(furnitureHeightField.getText());

            if (widthInches <= 0 || heightInches <= 0) {
                infoLabel.setText("<html><font color='red'>Erreur: Les dimensions doivent être positives!</font></html>");
                return;
            }

            mainWindow.editDimensionsPart(widthInches, heightInches);
            infoLabel.setText("<html><font color='green'>Pièce redimensionnée avec succès!</font></html>");
        } catch (IllegalArgumentException ex) {
            infoLabel.setText("<html><font color='red'>Erreur: format impérial invalide (ex: 4' 6 1/4\")</font></html>");
        }
    }

    private void createHeatingElement() {
        try {
            float width  = ImperialUtils.parseToInches(heatingWidthField.getText());
            float length = ImperialUtils.parseToInches(heatingLengthField.getText());
            float posX   = ImperialUtils.parseToInches(heatingPosXField.getText());
            float posY   = ImperialUtils.parseToInches(heatingPosYField.getText());

            if (width <= 0 || length <= 0) {
                heatingErrorLabel.setText("<html><font color='red'>Erreur: Les dimensions doivent être positives!</font></html>");
                return;
            }

            boolean isIrregular = mainWindow.isRoomIrregular();
            
            if (!isIrregular) {
                float roomWidth = mainWindow.getFurnitureWidth();
                float roomHeight = mainWindow.getFurnitureHeight();

                if (posX < 0 || posY < 0 || posX + width > roomWidth || posY + length > roomHeight) {
                    heatingErrorLabel.setText("<html><font color='red'>Erreur: L'élément doit être entièrement dans la pièce!</font></html>");
                    return;
                }

                float tolerance = 0.1f;
                boolean touchesWall =
                    (Math.abs(posX) < tolerance) ||
                    (Math.abs(posY) < tolerance) ||
                    (Math.abs((posX + width) - roomWidth) < tolerance) ||
                    (Math.abs((posY + length) - roomHeight) < tolerance);

                if (!touchesWall) {
                    heatingErrorLabel.setText("<html><font color='red'>Erreur: L'élément doit être collé à au moins un mur!</font></html>");
                    return;
                }
            }

            // Tenter de créer l'élément
            boolean success = mainWindow.addHeatingElement(width, length, posX, posY);
            
            if (success) {
                heatingErrorLabel.setText("<html><font color='green'>Élément chauffant créé avec succès!</font></html>");
            } else {
                if (isIrregular) {
                    heatingErrorLabel.setText("<html><font color='red'>Erreur: L'élément doit être entièrement dans la pièce!</font></html>");
                } else {
                    heatingErrorLabel.setText("<html><font color='red'>Erreur: Impossible de créer l'élément!</font></html>");
                }
            }
        } catch (IllegalArgumentException ex) {
            heatingErrorLabel.setText("<html><font color='red'>Erreur: format impérial invalide (ex: 4' 6 1/4\")</font></html>");
        }
    }

    private void modifierHeatingElement() {
        try {
            float newWidth  = ImperialUtils.parseToInches(heatingWidthField.getText());
            float newLength = ImperialUtils.parseToInches(heatingLengthField.getText());
            float newPosX   = ImperialUtils.parseToInches(heatingPosXField.getText());
            float newPosY   = ImperialUtils.parseToInches(heatingPosYField.getText());

            if (newWidth <= 0 || newLength <= 0) {
                heatingErrorLabel.setText("<html><font color='red'>Erreur: Les dimensions doivent être positives!</font></html>");
                return;
            }

            boolean isIrregular = mainWindow.isRoomIrregular();
            float roomWidth = mainWindow.getFurnitureWidth();
            float roomHeight = mainWindow.getFurnitureHeight();

            // Validation simple : l'élément doit être dans la pièce
            if (!isIrregular) {
                if (newPosX < 0 || newPosY < 0 || newPosX + newWidth > roomWidth || newPosY + newLength > roomHeight) {
                    heatingErrorLabel.setText("<html><font color='red'>Erreur: L'élément doit être entièrement dans la pièce!</font></html>");
                    return;
                }

                // Vérifier qu'il touche au moins un mur
                float tolerance = 0.1f;
                boolean touchesWall = (newPosX < tolerance) || (newPosY < tolerance) || 
                                     (Math.abs((newPosX + newWidth) - roomWidth) < tolerance) || 
                                     (Math.abs((newPosY + newLength) - roomHeight) < tolerance);

                if (!touchesWall) {
                    heatingErrorLabel.setText("<html><font color='red'>Erreur: L'élément doit être collé à au moins un mur!</font></html>");
                    return;
                }
            }

            // Appliquer directement les nouvelles valeurs
            mainWindow.editHeatingElementSelect(newWidth, newLength, newPosX, newPosY);

            heatingWidthField.setText(String.valueOf((int)newWidth));
            heatingLengthField.setText(String.valueOf((int)newLength));
            heatingPosXField.setText(String.valueOf((int)newPosX));
            heatingPosYField.setText(String.valueOf((int)newPosY));

            heatingErrorLabel.setText("<html><font color='green'>Élément chauffant modifié avec succès!</font></html>");
            updateElementInfo();
        } catch (IllegalArgumentException ex) {
            heatingErrorLabel.setText("<html><font color='red'>Erreur: format impérial invalide (ex: 4' 6 1/4\")</font></html>");
        }
    }

    /**
     * Affiche un message d'erreur pour les éléments chauffants
     */
    public void setHeatingErrorMessage(String htmlMessage) {
        if (heatingErrorLabel != null) {
            heatingErrorLabel.setText(htmlMessage);
        }
    }


    private void deleteHeatingElement() {
        mainWindow.deleteHeatingElementSelect();
        heatingErrorLabel.setText("<html><font color='green'>Élément chauffant supprimé avec succès!</font></html>");
        clearHeatingFields();
        editHeatingButton.setEnabled(false);
        deleteHeatingButton.setEnabled(false);
    }

    private void clearHeatingFields() {
        heatingWidthField.setText("50");
        heatingLengthField.setText("50");
        heatingPosXField.setText("0");
        heatingPosYField.setText("0");
    }

    private void modifierDrainPosition() {
        try {
            float drainLocalX = ImperialUtils.parseToInches(drainLocalXField.getText());
            float drainLocalY = ImperialUtils.parseToInches(drainLocalYField.getText());
            float drainDiameter = ImperialUtils.parseToInches(drainDiameterField.getText());

            if (drainLocalX < 0 || drainLocalY < 0) {
                furnitureErrorLabel.setText("<html><font color='red'>Erreur: Les positions doivent être positives!</font></html>");
                return;
            }

            if (drainDiameter <= 0) {
                furnitureErrorLabel.setText("<html><font color='red'>Erreur: Le diamètre doit être positif!</font></html>");
                return;
            }

            int selectedFurnitureId = mainWindow.getSelectedFurnitureId();
            IFurnitureReadOnly furniture = mainWindow.getFurnitureInfo(selectedFurnitureId);
            
            if (furniture == null || !furniture.hasDrain()) {
                furnitureErrorLabel.setText("<html><font color='red'>Erreur: Ce meuble n'a pas de drain!</font></html>");
                return;
            }

            // Vérifier que la position est dans le meuble
            float width = furniture.getDimension().getWidth();
            float length = furniture.getDimension().getLenght();
            
            if (drainLocalX > width || drainLocalY > length) {
                furnitureErrorLabel.setText("<html><font color='red'>Erreur: Le drain doit être à l'intérieur du meuble!<br>Max X: " + width + " pouces, Max Y: " + length + " pouces</font></html>");
                return;
            }

            boolean success = mainWindow.updateFurnitureDrainPosition(drainLocalX, drainLocalY, drainDiameter);
            
            if (success) {
                furnitureErrorLabel.setText("<html><font color='green'>Drain modifié avec succès!</font></html>");
                updateElementInfo();
            } else {
                furnitureErrorLabel.setText("<html><font color='red'>Erreur: Impossible de modifier le drain!</font></html>");
            }
        } catch (IllegalArgumentException ex) {
            furnitureErrorLabel.setText("<html><font color='red'>Erreur: format impérial invalide (ex: 4' 6 1/4\")</font></html>");
        }
    }

    public void updateElementInfo() {
        int selectedHeatingId = mainWindow.getSelectedHeatingElementId();
        int selectedFurnitureId = mainWindow.getSelectedFurnitureId();

        if (selectedHeatingId != -1) {
            IHeatingElementReadOnly element = mainWindow.getHeatingElementInfo(selectedHeatingId);
            if (element != null) {
                selectedFurnitureLabel.setText("Élément chauffant sélectionné: ID " + selectedHeatingId);
                infoLabel.setText("<html>Dimensions: " + (int)element.getDimension().getWidth() +
                                 " x " + (int)element.getDimension().getLenght() + " pouces" +
                                 "<br>Position: (" + (int)element.getPosition().getX() +
                                 ", " + (int)element.getPosition().getY() + ")</html>");

                heatingWidthField.setText(String.valueOf((int)element.getDimension().getWidth()));
                heatingLengthField.setText(String.valueOf((int)element.getDimension().getLenght()));
                heatingPosXField.setText(String.valueOf((int)element.getPosition().getX()));
                heatingPosYField.setText(String.valueOf((int)element.getPosition().getY()));

                editHeatingButton.setEnabled(true);
                deleteHeatingButton.setEnabled(true);
                
                editButton.setEnabled(false);
                deleteButton.setEnabled(false);
            }
        } else if (selectedFurnitureId != -1) {
            IFurnitureReadOnly furniture = mainWindow.getFurnitureInfo(selectedFurnitureId);
            if (furniture != null) {
                selectedFurnitureLabel.setText("Meuble sélectionné: ID " + selectedFurnitureId);
                
                String drainInfo = "";
                if (furniture.hasDrain()) {
                    drainInfo = String.format("<br>Drain local: (%.2f, %.2f) pouces", 
                        furniture.getDrainLocalX(), furniture.getDrainLocalY());
                }
                
                infoLabel.setText("<html>Type: " + furniture.getType().name() +
                                 "<br>Dimensions: " + furniture.getDimension().getWidth() +
                                 " x " + furniture.getDimension().getLenght() + " pouces" +
                                 "<br>Position: (" + furniture.getPosition().getX() +
                                 ", " + furniture.getPosition().getY() + ")" + 
                                 drainInfo + "</html>");

                typeComboBox.setSelectedItem(furniture.getType().name());
                widthField.setText(String.valueOf(furniture.getDimension().getWidth()));
                lengthField.setText(String.valueOf(furniture.getDimension().getLenght()));
                posXField.setText(String.valueOf(furniture.getPosition().getX()));
                posYField.setText(String.valueOf(furniture.getPosition().getY()));

                // Mettre à jour les champs drain
                if (furniture.hasDrain()) {
                    drainLocalXField.setText(String.valueOf(furniture.getDrainLocalX()));
                    drainLocalYField.setText(String.valueOf(furniture.getDrainLocalY()));
                    Float diameter = furniture.getDrainDiameter();
                    drainDiameterField.setText(diameter != null ? String.valueOf(diameter) : "2");
                    editDrainButton.setEnabled(true);
                } else {
                    drainLocalXField.setText("N/A");
                    drainLocalYField.setText("N/A");
                    drainDiameterField.setText("N/A");
                    editDrainButton.setEnabled(false);
                }

                editButton.setEnabled(true);
                deleteButton.setEnabled(true);
                
                editHeatingButton.setEnabled(false);
                deleteHeatingButton.setEnabled(false);
            }
        } else {
            selectedFurnitureLabel.setText("Aucun élément sélectionné");
            infoLabel.setText(" ");
            editButton.setEnabled(false);
            deleteButton.setEnabled(false);
            editHeatingButton.setEnabled(false);
            deleteHeatingButton.setEnabled(false);
            editDrainButton.setEnabled(false);
            clearFields();
            clearHeatingFields();
        }
    }

    public void updateFurnitureInfo() {
        updateElementInfo();
    }
    
    /**
     * Met à jour la liste des murs disponibles dans le sélecteur
     */
    private void clearFields() {
        widthField.setText("100");
        lengthField.setText("80");
        posXField.setText("50");
        posYField.setText("50");
        typeComboBox.setSelectedIndex(0);
    }

    private void addOrUpdateThermostat() {
        try {
            int wallId = thermostatWallComboBox.getSelectedIndex();
            float distance = Float.parseFloat(thermostatDistanceField.getText());

            if (distance < 0) {
                thermostatInfoLabel.setText("<html><font color='red'>La distance doit être positive</font></html>");
                return;
            }

            java.util.List<ca.ulaval.glo2004.domain.IThermostatReadOnly> thermostats = mainWindow.getThermostats();
            
            if (thermostats.isEmpty()) {
                mainWindow.addThermostat(wallId, distance);
                thermostatInfoLabel.setText("<html><font color='green'>Thermostat ajouté avec succès</font></html>");
            } else {
                int thermostatId = thermostats.get(0).getId();
                mainWindow.updateThermostat(thermostatId, wallId, distance);
                thermostatInfoLabel.setText("<html><font color='green'>Thermostat modifié avec succès</font></html>");
            }
            
            updateThermostatInfo();
            mainWindow.repaintDrawingPanel();
        } catch (NumberFormatException ex) {
            thermostatInfoLabel.setText("<html><font color='red'>Distance invalide</font></html>");
        }
    }

    private void deleteThermostat() {
        java.util.List<ca.ulaval.glo2004.domain.IThermostatReadOnly> thermostats = mainWindow.getThermostats();
        
        if (!thermostats.isEmpty()) {
            int thermostatId = thermostats.get(0).getId();
            mainWindow.deleteThermostat(thermostatId);
            thermostatInfoLabel.setText("<html><font color='green'>Thermostat supprimé</font></html>");
            updateThermostatInfo();
            mainWindow.repaintDrawingPanel();
        } else {
            thermostatInfoLabel.setText("<html><font color='red'>Aucun thermostat à supprimer</font></html>");
        }
    }

    public void updateThermostatInfo() {
        updateWallComboBox(); // Mettre à jour la liste des murs
        
        java.util.List<ca.ulaval.glo2004.domain.IThermostatReadOnly> thermostats = mainWindow.getThermostats();
        
        if (!thermostats.isEmpty()) {
            ca.ulaval.glo2004.domain.IThermostatReadOnly thermostat = thermostats.get(0);
            int wallId = thermostat.getWallId();
            String wallName = mainWindow.getWallName(wallId);
            thermostatInfoLabel.setText(String.format(
                "<html>Thermostat présent sur le mur <b>%s</b><br>Distance: %.1f pouces</html>",
                wallName, thermostat.getDistanceOnWall()
            ));
            thermostatInfoLabel.setForeground(Color.BLACK);
            
            if (wallId >= 0 && wallId < thermostatWallComboBox.getItemCount()) {
                thermostatWallComboBox.setSelectedIndex(wallId);
            }
            thermostatDistanceField.setText(String.format("%.1f", thermostat.getDistanceOnWall()));
        } else {
            thermostatInfoLabel.setText("Aucun thermostat");
            thermostatInfoLabel.setForeground(Color.GRAY);
        }
    }

    /**
     * Met à jour le combo box des murs en fonction du type de pièce et du nombre de murs
     */
    private void updateWallComboBox() {
        if (thermostatWallComboBox == null) return;
        
        thermostatWallComboBox.removeAllItems();
        int wallCount = mainWindow.getWallCount();
        
        for (int i = 0; i < wallCount; i++) {
            String wallName = mainWindow.getWallName(i);
            thermostatWallComboBox.addItem(wallName);
        }
    }

    // ========== Méthodes pour la gestion des murs ==========
    
    /**
     * Met à jour la liste des murs dans le combo box
     */
    public void updateWallSelector() {
        if (wallSelectorComboBox == null) return;
        
        wallSelectorComboBox.removeAllItems();
        
        if (!mainWindow.isRoomIrregular()) {
            wallInfoLabel.setText("<html><font color='orange'>Disponible uniquement pour les pièces irrégulières</font></html>");
            wallLengthField.setText("");
            wallLengthField.setEnabled(false);
            updateWallLengthButton.setEnabled(false);
            return;
        }
        
        wallLengthField.setEnabled(true);
        updateWallLengthButton.setEnabled(true);
        
        int wallCount = mainWindow.getWallCount();
        for (int i = 0; i < wallCount; i++) {
            String wallName = mainWindow.getWallName(i);
            wallSelectorComboBox.addItem(wallName);
        }
        
        if (wallCount > 0) {
            updateWallInfo();
        }
    }
    
    /**
     * Met à jour l'affichage des informations du mur sélectionné
     */
    private void updateWallInfo() {
        if (wallSelectorComboBox == null || !mainWindow.isRoomIrregular()) {
            return;
        }
        
        int selectedWallId = wallSelectorComboBox.getSelectedIndex();
        if (selectedWallId < 0) return;
        
        float wallLength = mainWindow.getWallLength(selectedWallId);
        wallLengthField.setText(ImperialUtils.formatInches(wallLength));
        wallInfoLabel.setText(" ");
    }
    
    /**
     * Modifie la longueur du mur sélectionné
     */
    private void updateWallLength() {
        if (!mainWindow.isRoomIrregular()) {
            wallInfoLabel.setText("<html><font color='red'>Fonctionnalité réservée aux pièces irrégulières</font></html>");
            return;
        }
        
        try {
            int selectedWallId = wallSelectorComboBox.getSelectedIndex();
            if (selectedWallId < 0) {
                wallInfoLabel.setText("<html><font color='red'>Veuillez sélectionner un mur</font></html>");
                return;
            }
            
            float newLength = ImperialUtils.parseToInches(wallLengthField.getText());
            
            if (newLength <= 0) {
                wallInfoLabel.setText("<html><font color='red'>La longueur doit être positive</font></html>");
                return;
            }
            
            if (newLength < 12) {
                wallInfoLabel.setText("<html><font color='orange'>Attention: longueur très courte (< 1 pied)</font></html>");
            }
            
            boolean success = mainWindow.updateWallLength(selectedWallId, newLength);
            
            if (success) {
                wallInfoLabel.setText("<html><font color='green'>Longueur du mur modifiée avec succès</font></html>");
                mainWindow.repaintDrawingPanel();
                updateWallInfo(); // Rafraîchir l'affichage
            } else {
                wallInfoLabel.setText("<html><font color='red'>Erreur: impossible de modifier le mur</font></html>");
            }
            
        } catch (IllegalArgumentException ex) {
            wallInfoLabel.setText("<html><font color='red'>Format invalide. Exemples: 5' 3\", 3 1/2\", 10.5</font></html>");
        }
    }


    // ========== Méthodes pour la membrane / fil chauffant ==========
    /**
     * Bouton : édition "manuelle" du fil chauffant.
     * On prend les valeurs des champs, on les convertit en pouces,
     * puis on délègue à MainWindow.
     */
    private void editHeatingWireManually() {

        try {
            float spacing = ImperialUtils.parseToInches(membraneSpacingField.getText());
            float wireLength = ImperialUtils.parseToInches(heatingWireLengthField.getText());


            mainWindow.editHeatingWireManually(spacing, wireLength);

        } catch (NumberFormatException ex) {
            System.out.println("[EditPanel] Erreur de parsing: " + ex.getMessage());
        }
    }

    /**
     * Bouton : génération automatique du fil chauffant.
     */
    private void generateHeatingWire() {
        try {
            float spacing = ImperialUtils.parseToInches(membraneSpacingField.getText());
            float wireLength = ImperialUtils.parseToInches(heatingWireLengthField.getText());

            if (spacing <= 0 || wireLength <= 0) {
                heatingErrorLabel.setText("<html><font color='red'>Erreur: l'espacement et la longueur doivent être positifs.</font></html>");
                return;
            }

            if (!mainWindow.hasThermostatInCurrentRoom()) {
                heatingErrorLabel.setText(
                    "<html><font color='red'>Erreur : aucun thermostat n'est présent.</font></html>"
                );
                return;
            }

            heatingErrorLabel.setText(" ");
            mainWindow.generateHeatingWire(spacing, wireLength);

        } catch (NumberFormatException ex) {
            heatingErrorLabel.setText("<html><font color='red'>Erreur: format de longueur invalide.</font></html>");
        }
    }


    private void resetHeatingWire() {
        mainWindow.resetHeatingWire();
    }

    private void exitHeatingWireEditMode() {
        mainWindow.exitHeatingWireEditMode();
    }

    public void showHeatingWireError(String message) {
        if (heatingErrorLabel != null) {
            heatingErrorLabel.setText("<html><font color='red'>" + message + "</font></html>");
        }
    }

    public void clearHeatingWireError() {
        if (heatingErrorLabel != null) {
            heatingErrorLabel.setText(" ");
        }
    }

    /**
     * Change l'onglet actif pour afficher l'onglet "Pièce"
     */
    public void switchToPieceTab() {
        if (tabbedPane != null) {
            // L'onglet "Pièce" est à l'index 4 :
            // 0 = Informations
            // 1 = Meubles
            // 2 = Chauffage
            // 3 = Thermostat
            // 4 = Pièce
            // 5 = Murs
            tabbedPane.setSelectedIndex(4);
        }
    }
}