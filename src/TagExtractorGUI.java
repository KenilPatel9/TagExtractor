import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.List;

public class TagExtractorGUI extends JFrame {

    // GUI components
    private JTextField txtDocFile;
    private JTextField txtStopFile;
    private JTextArea txtOutput;

    // Data
    private File documentFile;
    private File stopWordFile;
    private Set<String> stopWords = new HashSet<>();
    private Map<String, Integer> tagMap = new HashMap<>();

    public TagExtractorGUI() {
        super("Tag / Keyword Extractor - Lab 08");

        initComponents();

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(800, 500);
        setLocationRelativeTo(null); // center
    }

    private void initComponents() {
        // ----- Top panel: choose files -----
        JPanel filePanel = new JPanel(new GridLayout(2, 1));

        JPanel docPanel = new JPanel(new BorderLayout(5, 5));
        JButton btnChooseDoc = new JButton("Choose Text File...");
        txtDocFile = new JTextField();
        txtDocFile.setEditable(false);
        docPanel.add(new JLabel("Document: "), BorderLayout.WEST);
        docPanel.add(txtDocFile, BorderLayout.CENTER);
        docPanel.add(btnChooseDoc, BorderLayout.EAST);

        JPanel stopPanel = new JPanel(new BorderLayout(5, 5));
        JButton btnChooseStop = new JButton("Choose Stop-word File...");
        txtStopFile = new JTextField();
        txtStopFile.setEditable(false);
        stopPanel.add(new JLabel("Stop words: "), BorderLayout.WEST);
        stopPanel.add(txtStopFile, BorderLayout.CENTER);
        stopPanel.add(btnChooseStop, BorderLayout.EAST);

        filePanel.add(docPanel);
        filePanel.add(stopPanel);

        // ----- Middle panel: buttons -----
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnExtract = new JButton("Extract Tags");
        JButton btnSave = new JButton("Save Results...");
        buttonPanel.add(btnExtract);
        buttonPanel.add(btnSave);

        // ----- Center: output area -----
        txtOutput = new JTextArea();
        txtOutput.setEditable(false);
        txtOutput.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane scrollPane = new JScrollPane(txtOutput);

        // ----- Layout frame -----
        setLayout(new BorderLayout(5, 5));
        add(filePanel, BorderLayout.NORTH);
        add(buttonPanel, BorderLayout.CENTER);
        add(scrollPane, BorderLayout.SOUTH);

        // ----- Wire up actions -----
        btnChooseDoc.addActionListener(e -> chooseDocumentFile());
        btnChooseStop.addActionListener(e -> chooseStopWordFile());
        btnExtract.addActionListener(e -> extractTags());
        btnSave.addActionListener(e -> saveResults());
    }

    private void chooseDocumentFile() {
        JFileChooser chooser = new JFileChooser();
        int result = chooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            documentFile = chooser.getSelectedFile();
            txtDocFile.setText(documentFile.getAbsolutePath());
        }
    }

    private void chooseStopWordFile() {
        JFileChooser chooser = new JFileChooser();
        int result = chooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            stopWordFile = chooser.getSelectedFile();
            txtStopFile.setText(stopWordFile.getAbsolutePath());
            loadStopWords();
        }
    }

    private void loadStopWords() {
        stopWords.clear();
        if (stopWordFile == null) return;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(stopWordFile), StandardCharsets.UTF_8))) {

            String line;
            while ((line = reader.readLine()) != null) {
                String word = line.trim().toLowerCase();
                if (!word.isEmpty()) {
                    stopWords.add(word);
                }
            }

            txtOutput.setText("Loaded " + stopWords.size() + " stop words.\n");

        } catch (IOException e) {
            JOptionPane.showMessageDialog(this,
                    "Error loading stop words: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void extractTags() {
        if (documentFile == null) {
            JOptionPane.showMessageDialog(this, "Please choose a document file first.");
            return;
        }
        if (stopWordFile == null || stopWords.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please choose a stop-word file first.");
            return;
        }

        tagMap.clear();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(documentFile), StandardCharsets.UTF_8))) {

            String line;
            while ((line = reader.readLine()) != null) {
                processLine(line);
            }

        } catch (IOException e) {
            JOptionPane.showMessageDialog(this,
                    "Error reading document: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Sort tags by frequency (descending), then alphabetically
        List<Map.Entry<String, Integer>> entries = new ArrayList<>(tagMap.entrySet());
        entries.sort((e1, e2) -> {
            int cmp = Integer.compare(e2.getValue(), e1.getValue()); // freq desc
            if (cmp != 0) return cmp;
            return e1.getKey().compareTo(e2.getKey()); // word asc
        });

        StringBuilder sb = new StringBuilder();
        sb.append("Tags for file: ").append(documentFile.getName()).append("\n\n");
        sb.append(String.format("%-20s %s%n", "WORD", "COUNT"));
        sb.append("----------------------------------------\n");

        for (Map.Entry<String, Integer> entry : entries) {
            sb.append(String.format("%-20s %d%n", entry.getKey(), entry.getValue()));
        }

        txtOutput.setText(sb.toString());
    }

    private void processLine(String line) {
        // Split on whitespace
        String[] tokens = line.split("\\s+");
        for (String token : tokens) {
            // Remove non-letter characters, make lowercase
            String cleaned = token.replaceAll("[^A-Za-z]", "").toLowerCase();
            if (cleaned.isEmpty()) continue;

            // Check stop-words
            if (stopWords.contains(cleaned)) continue;

            // Add to map
            int oldCount = tagMap.getOrDefault(cleaned, 0);
            tagMap.put(cleaned, oldCount + 1);
        }
    }

    private void saveResults() {
        if (tagMap.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No tags to save. Run Extract Tags first.");
            return;
        }

        JFileChooser chooser = new JFileChooser();
        int result = chooser.showSaveDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File outFile = chooser.getSelectedFile();

        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(outFile), StandardCharsets.UTF_8))) {

            writer.write(txtOutput.getText());

            JOptionPane.showMessageDialog(this, "Results saved to:\n" + outFile.getAbsolutePath());

        } catch (IOException e) {
            JOptionPane.showMessageDialog(this,
                    "Error saving results: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            TagExtractorGUI gui = new TagExtractorGUI();
            gui.setVisible(true);
        });
    }
}
