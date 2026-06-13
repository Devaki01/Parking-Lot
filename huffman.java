import java.util.HashMap;
import java.util.Map;
import java.util.PriorityQueue;

// Node class representing each element in the Huffman Tree
class HuffmanNode implements Comparable<HuffmanNode> {
    char data;
    int frequency;
    HuffmanNode left, right;

    // Constructor for leaf nodes
    public HuffmanNode(char data, int frequency) {
        this.data = data;
        this.frequency = frequency;
        this.left = null;
        this.right = null;
    }

    // Constructor for internal nodes (combining frequencies)
    public HuffmanNode(int frequency, HuffmanNode left, HuffmanNode right) {
        this.data = '\0'; // Internal nodes don't hold actual character data
        this.frequency = frequency;
        this.left = left;
        this.right = right;
    }

    // Rules: Priority queue uses frequency to order nodes (Min-Heap)
    @Override
    public int compareTo(HuffmanNode o) {
        return Integer.compare(this.frequency, o.frequency);
    }
}

public class HuffmanEncoder {

    // Generates Prefix-free Huffman Codes by traversing the tree
    private static void generateCodes(HuffmanNode root, String code, Map<Character, String> huffmanCodes) {
        if (root == null) {
            return;
        }

        // Leaf node discovered: Store its binary path code
        if (root.left == null && root.right == null) {
            huffmanCodes.put(root.data, code);
            return;
        }

        // Traverse left (append '0') and right (append '1')
        generateCodes(root.left, code + "0", huffmanCodes);
        generateCodes(root.right, code + "1", huffmanCodes);
    }

    // Core Method to Build the Huffman Tree
    public static HuffmanNode buildTree(String text) {
        if (text == null || text.isEmpty()) {
            return null;
        }

        // 1. Build Frequency Table
        Map<Character, Integer> frequencyMap = new HashMap<>();
        for (char c : text.toCharArray()) {
            frequencyMap.put(c, frequencyMap.getOrDefault(c, 0) + 1);
        }

        // 2. Initialize Min-Heap Priority Queue
        PriorityQueue<HuffmanNode> priorityQueue = new PriorityQueue<>();
        for (Map.Entry<Character, Integer> entry : frequencyMap.entrySet()) {
            priorityQueue.add(new HuffmanNode(entry.getKey(), entry.getValue()));
        }

        // Handle edge case where text contains only one unique character
        if (priorityQueue.size() == 1) {
            HuffmanNode singleNode = priorityQueue.poll();
            return new HuffmanNode(singleNode.frequency, singleNode, null);
        }

        // 3. Merge lowest frequencies iteratively until one root remains
        while (priorityQueue.size() > 1) {
            HuffmanNode leftChild = priorityQueue.poll();
            HuffmanNode rightChild = priorityQueue.poll();

            int combinedFrequency = leftChild.frequency + rightChild.frequency;
            HuffmanNode parentNode = new HuffmanNode(combinedFrequency, leftChild, rightChild);

            priorityQueue.add(parentNode);
        }

        return priorityQueue.peek(); // Root of the tree
    }

    // Encodes input text into a compressed binary string
    public static String encode(String text, Map<Character, String> huffmanCodes) {
        StringBuilder encodedString = new StringBuilder();
        for (char c : text.toCharArray()) {
            encodedString.append(huffmanCodes.get(c));
        }
        return encodedString.toString();
    }

    // Decodes compressed binary string back into original text using the tree
    public static String decode(String encodedText, HuffmanNode root) {
        if (root == null || encodedText.isEmpty()) {
            return "";
        }

        StringBuilder decodedString = new StringBuilder();
        HuffmanNode currentNode = root;

        for (char bit : encodedText.toCharArray()) {
            // Traverse down the tree based on the bit value
            if (bit == '0') {
                currentNode = currentNode.left;
            } else if (bit == '1') {
                currentNode = currentNode.right;
            }

            // If leaf node is reached, append character and reset traversal to root
            if (currentNode.left == null && currentNode.right == null) {
                decodedString.append(currentNode.data);
                currentNode = root;
            }
        }

        return decodedString.toString();
    }

    // Driver execution block to test system functionality
    public static void main(String[] args) {
        String originalText = "huffman encoding example";
        System.out.println("Original Text: " + originalText);

        // Build Tree
        HuffmanNode root = buildTree(originalText);

        // Generate Code Map
        Map<Character, String> huffmanCodes = new HashMap<>();
        generateCodes(root, "", huffmanCodes);

        System.out.println("\n--- Generated Huffman Codes ---");
        huffmanCodes.forEach((character, code) -> 
            System.out.println("'" + character + "' : " + code)
        );

        // Perform Encoding
        String encodedText = encode(originalText, huffmanCodes);
        System.out.println("\nEncoded Binary String: " + encodedText);

        // Perform Decoding
        String decodedText = decode(encodedText, root);
        System.out.println("Decoded String:        " + decodedText);
    }
}
