package run_multi_files;

import java.util.*;
import java.io.File;
import java.io.FileNotFoundException;

public class ReadFileTSP {

    // Lớp chứa các tham số cấu hình của file TSP
    public static class TSPHeader {
        public int DIMENSION = 0;
        public String EDGE_WEIGHT_TYPE = null;
        public String EDGE_WEIGHT_FORMAT = null;
        public String NODE_COORD_TYPE = null;
        public String DISPLAY_DATA_TYPE = null;

        @Override
        public String toString() {
            return "TSPHeader { " +
                    "DIMENSION=" + DIMENSION +
                    ", EDGE_WEIGHT_TYPE='" + EDGE_WEIGHT_TYPE + '\'' +
                    ", EDGE_WEIGHT_FORMAT='" + EDGE_WEIGHT_FORMAT + '\'' +
                    ", NODE_COORD_TYPE='" + NODE_COORD_TYPE + '\'' +
                    ", DISPLAY_DATA_TYPE='" + DISPLAY_DATA_TYPE + '\'' +
                    " }";
        }
    }

    // Hàm đọc metadata từ đầu file
    public static TSPHeader readHeader(String filepath) {
        TSPHeader header = new TSPHeader();

        try (Scanner scanner = new Scanner(new File(filepath))) {
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine().trim();

                if (line.isEmpty()) continue;

                // Dừng đọc Header nếu dòng bắt đầu bằng một chữ số (hoặc số âm)
                if (line.matches("^-?\\d.*")) {
                    break;
                }

                if (line.contains(":")) {
                    String[] parts = line.split(":", 2);
                    String key = parts[0].trim().toUpperCase();
                    String value = parts[1].trim().toUpperCase();

                    switch (key) {
                        case "DIMENSION":
                            header.DIMENSION = Integer.parseInt(value);
                            break;
                        case "EDGE_WEIGHT_TYPE":
                            header.EDGE_WEIGHT_TYPE = value;
                            break;
                        case "EDGE_WEIGHT_FORMAT":
                            header.EDGE_WEIGHT_FORMAT = value;
                            break;
                        case "NODE_COORD_TYPE":
                            header.NODE_COORD_TYPE = value;
                            break;
                        case "DISPLAY_DATA_TYPE":
                            header.DISPLAY_DATA_TYPE = value;
                            break;
                    }
                }
            }
        } catch (FileNotFoundException e) {
            System.out.println("Lỗi: Không tìm thấy file " + filepath);
            return null;
        } catch (Exception e) {
            System.out.println("Lỗi khi đọc header file: " + filepath);
            e.printStackTrace();
            return null;
        }
        return header;
    }

    // Hàm hỗ trợ chuyển đổi tọa độ DDD.MM sang Radian theo chuẩn TSPLIB GEO
    private static double toGeoRadian(double coordinate) {
        int deg = (int) coordinate;
        double min = coordinate - deg;
        double PI = 3.141592;
        return PI * (deg + 5.0 * min / 3.0) / 180.0;
    }

    // Hàm chính để đọc và tính toán/khởi tạo ma trận chi phí
    public static int[][] calculateCostMatrix(String filepath, TSPHeader header) {
        if (header == null || header.DIMENSION <= 0) {
            return null;
        }

        int[][] costMatrix = new int[header.DIMENSION][header.DIMENSION];
        double[][] coords = new double[header.DIMENSION][2];

        try (Scanner scanner = new Scanner(new File(filepath))) {
            boolean isCoordSection = false;
            boolean isWeightSection = false;
            int nodeCount = 0;

            // Các biến phục vụ việc đọc ma trận EXPLICIT
            int currentRow = 0;
            int currentCol = 0;

            while (scanner.hasNextLine()) {
                String line = scanner.nextLine().trim();

                if (line.isEmpty() || line.equals("EOF")) continue;

                // --- 1. Nhận diện các Section ---
                if (line.startsWith("NODE_COORD_SECTION")) {
                    isCoordSection = true;
                    isWeightSection = false;
                    continue;
                } else if (line.startsWith("EDGE_WEIGHT_SECTION")) {
                    isWeightSection = true;
                    isCoordSection = false;

                    // Khởi tạo chỉ số cột tùy thuộc vào định dạng ma trận
                    currentRow = 0;
                    if ("UPPER_ROW".equals(header.EDGE_WEIGHT_FORMAT)) {
                        currentCol = 1;
                    } else {
                        currentCol = 0;
                    }
                    continue;
                } else if (line.startsWith("DISPLAY_DATA_SECTION")) {
                    break;
                }

                // --- 2. Đọc tọa độ (nếu có) ---
                if (isCoordSection) {
                    String[] parts = line.split("\\s+");
                    List<Double> numbers = new ArrayList<>();
                    for (String part : parts) {
                        if (!part.isEmpty()) {
                            numbers.add(Double.parseDouble(part));
                        }
                    }

                    if (numbers.size() >= 3) {
                        coords[nodeCount][0] = numbers.get(1); // X
                        coords[nodeCount][1] = numbers.get(2); // Y
                        nodeCount++;
                    }

                    if (nodeCount == header.DIMENSION) {
                        isCoordSection = false;
                    }
                }

                // --- 3. Đọc trực tiếp ma trận trọng số EXPLICIT (nếu có) ---
                else if (isWeightSection) {
                    String[] parts = line.split("\\s+");
                    for (String part : parts) {
                        if (part.isEmpty()) continue;

                        int weight = Integer.parseInt(part);

                        if ("UPPER_ROW".equals(header.EDGE_WEIGHT_FORMAT)) {
                            costMatrix[currentRow][currentCol] = weight;
                            costMatrix[currentCol][currentRow] = weight; // Đối xứng
                            currentCol++;

                            if (currentCol >= header.DIMENSION) {
                                currentRow++;
                                currentCol = currentRow + 1;
                            }
                        }
                        else if ("FULL_MATRIX".equals(header.EDGE_WEIGHT_FORMAT)) {
                            costMatrix[currentRow][currentCol] = weight;
                            currentCol++;

                            if (currentCol >= header.DIMENSION) {
                                currentRow++;
                                currentCol = 0;
                            }
                        }
                        else if ("LOWER_DIAG_ROW".equals(header.EDGE_WEIGHT_FORMAT)) {
                            costMatrix[currentRow][currentCol] = weight;
                            costMatrix[currentCol][currentRow] = weight; // Đối xứng
                            currentCol++;

                            if (currentCol > currentRow) {
                                currentRow++;
                                currentCol = 0;
                            }
                        }
                    }
                }
            }

            // --- 4. TÍNH TOÁN MA TRẬN TỪ TỌA ĐỘ (NẾU KHÔNG PHẢI EXPLICIT) ---
            if (!"EXPLICIT".equals(header.EDGE_WEIGHT_TYPE)) {

                if ("EUC_2D".equals(header.EDGE_WEIGHT_TYPE)) {
                    for (int i = 0; i < header.DIMENSION; i++) {
                        for (int j = 0; j < header.DIMENSION; j++) {
                            if (i == j) costMatrix[i][j] = 0;
                            else {
                                double dx = coords[i][0] - coords[j][0];
                                double dy = coords[i][1] - coords[j][1];
                                costMatrix[i][j] = (int) Math.round(Math.sqrt(dx * dx + dy * dy));
                            }
                        }
                    }
                }
                else if ("GEO".equals(header.EDGE_WEIGHT_TYPE)) {
                    double RRR = 6378.388;
                    for (int i = 0; i < header.DIMENSION; i++) {
                        for (int j = 0; j < header.DIMENSION; j++) {
                            if (i == j) costMatrix[i][j] = 0;
                            else {
                                double latitudeI = toGeoRadian(coords[i][0]);
                                double longitudeI = toGeoRadian(coords[i][1]);
                                double latitudeJ = toGeoRadian(coords[j][0]);
                                double longitudeJ = toGeoRadian(coords[j][1]);

                                double q1 = Math.cos(longitudeI - longitudeJ);
                                double q2 = Math.cos(latitudeI - latitudeJ);
                                double q3 = Math.cos(latitudeI + latitudeJ);

                                costMatrix[i][j] = (int) (RRR * Math.acos(0.5 * ((1.0 + q1) * q2 - (1.0 - q1) * q3)) + 1.0);
                            }
                        }
                    }
                }
                else if ("ATT".equals(header.EDGE_WEIGHT_TYPE)) {
                    for (int i = 0; i < header.DIMENSION; i++) {
                        for (int j = 0; j < header.DIMENSION; j++) {
                            if (i == j) costMatrix[i][j] = 0;
                            else {
                                double dx = coords[i][0] - coords[j][0];
                                double dy = coords[i][1] - coords[j][1];
                                double rij = Math.sqrt((dx * dx + dy * dy) / 10.0);
                                int tij = (int) Math.round(rij);

                                if (tij < rij) {
                                    costMatrix[i][j] = tij + 1;
                                } else {
                                    costMatrix[i][j] = tij;
                                }
                            }
                        }
                    }
                }
                else {
                    System.out.println("Định dạng EDGE_WEIGHT_TYPE chưa được hỗ trợ: " + header.EDGE_WEIGHT_TYPE);
                    return null;
                }
            }

        } catch (Exception e) {
            System.out.println("Lỗi trong quá trình tính toán ma trận chi phí từ file: " + filepath);
            e.printStackTrace();
            return null;
        }

        return costMatrix;
    }
}