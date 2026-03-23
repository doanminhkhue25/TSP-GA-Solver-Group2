package run_multi_files;
import java.util.*;
import java.io.*;

import java.util.ArrayList;
import java.util.List;
public class TSP_GA_MULTI_FILES {
    private static int[][] COST_MATRIX;
    private static int NUM_CITIES;
    private static final int POPULATION_SIZE = 50;
    private static final int GENERATIONS = 500;
    private static final double MUTATION_RATE = 0.1;

    static class Individual implements Comparable<Individual> { //Individual means x_i
        int[] chromosome;
        int cost;
        int fitness;

        public Individual(int[] chromosome) {
            this.chromosome = chromosome.clone();
            this.cost = calculateCost(this.chromosome);
            this.fitness = -this.cost;
        }

        @Override
        public int compareTo(Individual other) {
            return Integer.compare(this.cost, other.cost);
        }

        // ===== MAIN ========
        public static void main(String[] args) {
            String folderPath = "C:\\Users\\ASUS\\IdeaProjects\\EC\\src\\data";
            File folder = new File(folderPath);

            // Lọc ra tất cả các file có đuôi .tsp
            File[] listOfFiles = folder.listFiles((dir, name) -> name.endsWith(".tsp"));

            if (listOfFiles == null || listOfFiles.length == 0) {
                System.out.println("Không tìm thấy file .tsp nào trong thư mục: " + folderPath);
                return;
            }

            System.out.println("Tìm thấy " + listOfFiles.length + " file...\n");

            // 2. Chạy GA cho từng file
            System.out.println("--- XẤP XỈ KẾT QUẢ TỐT NHẤT SAU " + GENERATIONS + " THẾ HỆ ---");
            for (File file : listOfFiles) {
                System.out.println("==================================================");
                System.out.println("Đang giải bài toán: " + file.getName());

                // Nếu đọc file thành công thì mới chạy GA
                if (loadTSPFile(file.getAbsolutePath())) {
                    runGA(file.getName());
                } else {
                    System.out.println("Bỏ qua file " + file.getName() + " do không đúng định dạng hỗ trợ.");
                }
            }
        }
        private static void runGA(String fileName) {
            long startTime = System.currentTimeMillis(); // Đo thời gian chạy

            List<Individual> population = initializePopulation();
            int currentGeneration = 0;

            while (currentGeneration < GENERATIONS) {
                List<Individual> offspringPopulation = new ArrayList<>();
                while (offspringPopulation.size() < POPULATION_SIZE) {
                    Individual parent1 = tournamentSelection(population);
                    Individual parent2 = tournamentSelection(population);
                    int[] childChromosome = cycleCrossover(parent1.chromosome, parent2.chromosome);

                    if (Math.random() < MUTATION_RATE) {
                        swapMutation(childChromosome);
                    }
                    offspringPopulation.add(new Individual(childChromosome));
                }

                List<Individual> combinedPopulation = new ArrayList<>();
                combinedPopulation.addAll(population);
                combinedPopulation.addAll(offspringPopulation);
                Collections.sort(combinedPopulation);
                population = new ArrayList<>(combinedPopulation.subList(0, POPULATION_SIZE));

                currentGeneration++;
            }
            long endTime = System.currentTimeMillis();
            Individual bestGlobal = population.get(0);


            System.out.print("Hành trình: ");
            for (int city : bestGlobal.chromosome) {
                System.out.print((city + 1) + " -> "); // Cộng 1 để in ra đúng số thứ tự thành phố 1-9
            }
            System.out.println((bestGlobal.chromosome[0] + 1)); // in thành phố bắt đầu để kết thúc chu trình
            System.out.println("Chi phí (Cost): " + bestGlobal.cost);

            System.out.println("-> Thời gian chạy: " + (endTime - startTime) + " ms");
            System.out.println();
        }

        // ======== HÀM ĐỌC FILE GHI RA MA TRẬN CHI PHÍ ================
        private static boolean loadTSPFile(String filepath) {
            try {
                Scanner scanner = new Scanner(new File(filepath));
                boolean readingCoords = false;
                boolean readingWeights = false;
                List<double[]> coordsList = new ArrayList<>();
                String edgeWeightType = "EUC_2D"; // Mặc định
                String edgeWeightFormat = ""; // Lưu định dạng của ma trận trọng số

                int currentRow = 0;
                int currentCol = 0;

                while (scanner.hasNextLine()) {
                    String line = scanner.nextLine().trim();
                    if (line.isEmpty()) continue;

                    // 1. Phân tích các Header
                    if (line.startsWith("DIMENSION")) {
                        NUM_CITIES = Integer.parseInt(line.split(":")[1].trim());
                        COST_MATRIX = new int[NUM_CITIES][NUM_CITIES];
                    } else if (line.startsWith("EDGE_WEIGHT_TYPE")) {
                        edgeWeightType = line.split(":")[1].trim();
                    } else if (line.startsWith("EDGE_WEIGHT_FORMAT")) {
                        edgeWeightFormat = line.split(":")[1].trim();
                    }
                    // 2. Phát hiện các Section
                    else if (line.startsWith("NODE_COORD_SECTION")) {
                        readingCoords = true;
                        readingWeights = false;
                    } else if (line.startsWith("EDGE_WEIGHT_SECTION")) {
                        readingWeights = true;
                        readingCoords = false;
                        currentRow = 0;
                        // Nếu là UPPER_ROW, cột bắt đầu từ currentRow + 1. Nếu FULL_MATRIX, cột bắt đầu từ 0.
                        currentCol = edgeWeightFormat.equals("UPPER_ROW") ? 1 : 0;
                    } else if (line.startsWith("DISPLAY_DATA_SECTION") || line.equals("EOF")) {
                        // Dừng đọc dữ liệu khi gặp display data hoặc EOF
                        readingCoords = false;
                        readingWeights = false;
                        if (line.equals("EOF")) break;
                    }
                    // 3. Xử lý tọa độ EUC_2D
                    else if (readingCoords) {
                        String[] parts = line.split("\\s+");
                        if (parts.length >= 3) {
                            coordsList.add(new double[]{
                                    Double.parseDouble(parts[1]),
                                    Double.parseDouble(parts[2])
                            });
                        }
                    }
                    // 4. Xử lý EXPLICIT Weights (cả UPPER_ROW và FULL_MATRIX)
                    else if (readingWeights) {
                        String[] parts = line.split("\\s+");
                        for (String part : parts) {
                            if (part.isEmpty()) continue;

                            int weight = Integer.parseInt(part);

                            if (edgeWeightFormat.equals("UPPER_ROW")) {
                                COST_MATRIX[currentRow][currentCol] = weight;
                                COST_MATRIX[currentCol][currentRow] = weight;

                                currentCol++;
                                if (currentCol >= NUM_CITIES) {
                                    currentRow++;
                                    currentCol = currentRow + 1;
                                }
                            } else if (edgeWeightFormat.equals("FULL_MATRIX")) {
                                COST_MATRIX[currentRow][currentCol] = weight;

                                currentCol++;
                                if (currentCol >= NUM_CITIES) {
                                    currentRow++;
                                    currentCol = 0;
                                }
                            }
                        }
                    }
                }
                scanner.close();

                // 5. Tính toán ma trận cho EUC_2D nếu cần
                if (edgeWeightType.equals("EUC_2D") && coordsList.size() == NUM_CITIES) {
                    for (int i = 0; i < NUM_CITIES; i++) {
                        for (int j = 0; j < NUM_CITIES; j++) {
                            double dx = coordsList.get(i)[0] - coordsList.get(j)[0];
                            double dy = coordsList.get(i)[1] - coordsList.get(j)[1];
                            COST_MATRIX[i][j] = (int) Math.round(Math.sqrt(dx * dx + dy * dy));
                        }
                    }
                }

                return NUM_CITIES > 0;
            } catch (Exception e) {
                e.printStackTrace();
                return false;
            }
        }

        // --- CÁC HÀM HỖ TRỢ (Giữ nguyên logic như cũ) ---

        // 1. Khởi tạo quần thể ban đầu
        private static List<Individual> initializePopulation() {
            List<Individual> pop = new ArrayList<>();

            //taạo mảng ban đầu có giá trị từ 0 -> NUM_CITIES - 1
            int[] base = new int[NUM_CITIES];
            for (int i = 0; i < NUM_CITIES; i++) {
                base[i] = i;
            }

            //tạo quần thể gồm POPULATION_SIZE cá thể
            for (int i = 0; i < POPULATION_SIZE; i++) {
                int[] chromo = base.clone(); //một mảng mới hoàn toàn, chứa các giá trị giống hệt base (vì các phần tử của base ở dạng nguyên thủy)
                shuffleArray(chromo); // trộn mảng để tạo một hoán vị mới của base
                pop.add(new Individual(chromo)); //thêm vào list
            }
            return pop;
        }

        // 2. Tính chi phí chu trình
        private static int calculateCost(int[] chromo) {
            int totalCost = 0;
            for (int i = 0; i < NUM_CITIES - 1; i++) {
                int from = chromo[i];
                int to = chromo[i + 1];
                totalCost += COST_MATRIX[from][to];
            }
            return totalCost + COST_MATRIX[chromo[NUM_CITIES - 1]][chromo[0]];
        }
        // 3. Chọn lọc giao đấu (Tournament Selection)
        // -> chọn 1 cá thể tốt nhất trong 3 cá thể được chọn ngẫu nhiên từ quần thể
        private static Individual tournamentSelection(List<Individual> population) {
            Random random = new Random();
            Individual best = null; // Khởi tạo "nhà vô địch" tạm thời

            // Tổ chức giải đấu với 3 "vận động viên" (Tournament Size = 3)
            for (int i = 0; i < 3; i++) {
                // Bốc mẫu ngẫu nhiên 1 cá thể từ quần thể
                Individual ind = population.get(random.nextInt(POPULATION_SIZE));
                if (best == null || ind.cost < best.cost) { // tìm cá thể có cost thấp nhất trog 3 cá thể được chọn ngẫu nhiên
                    best = ind;
                }
            }
            return best;
        }
        //4. Lai ghép chu trình
        private static int[] cycleCrossover(int[] parent1, int[] parent2) {
            int[] child = new int[NUM_CITIES];
            Arrays.fill(child, -1); // Khởi tạo mảng con toàn số -1 (nghĩa là chưa có gen nào)
            boolean[] visited = new boolean[NUM_CITIES]; // Mảng đánh dấu vị trí đã được đưa vào chu trình chưa
            boolean takeFromP1 = true; // Biến cờ (flag) quyết định lượt này sẽ lấy gen từ Cha 1 hay Cha 2

            for (int i = 0; i < NUM_CITIES; i++) {
                if (!visited[i]) {
                    int currIdx = i; // // Bắt đầu một chu trình mới tại vị trí i
                    while (!visited[currIdx]) { // chu trình dừng khi quay về vị trí ban đầu (được thăm lại)
                        visited[currIdx] = true; // Đánh dấu đã đi qua vị trí này

                        // Nhặt gen thả vào cá thể con:
                        // Nếu takeFromP1 đang là true -> lấy gen của Cha 1. Ngược lại lấy Cha 2.
                        child[currIdx] = takeFromP1 ? parent1[currIdx] : parent2[currIdx];

                        // TÌM MẮT XÍCH TIẾP THEO CỦA CHU TRÌNH:
                        int val = parent2[currIdx]; // Nhìn xuống dưới xem Cha 2 đang giữ số mấy (chỉ cần xem cha 2 thôi, vì kể cả đang lấy chu trình từ cha 1 hay 2 thì đều có thể tìm nextIdx bằng cách tìm val từ cha 2 và duyệt cha 1 tìm nextIdx)
                        int nextIdx = -1;

                        //// Quét dọc theo Cha 1 xem con số 'val' đó đang nằm ở vị trí nào
                        for (int k = 0; k < NUM_CITIES; k++) {
                            if (parent1[k] == val) {
                                nextIdx = k;
                                break;
                            }
                        }
                        currIdx = nextIdx; // Cập nhật vị trí hiện tại để vòng lặp while tiếp tục
                    }
                    takeFromP1 = !takeFromP1; // Đảo cờ
                }
            }
            return child;
        }
        // 5. Đột biến hoán đổi (Swap Mutation)
        private static void swapMutation(int[] chromo) {
            Random rand = new Random();
            int pos1 = rand.nextInt(NUM_CITIES);
            int pos2 = rand.nextInt(NUM_CITIES);

            int temp = chromo[pos1];
            chromo[pos1] = chromo[pos2];
            chromo[pos2] = temp;
        }

        // Hàm tiện ích: Đảo ngẫu nhiên mảng
        private static void shuffleArray(int[] array) {
            Random random = new Random();
            for (int i = array.length - 1; i > 0; i--) {
                //chọn ngẫu nhiên một chỉ số từ 0 đến i
                int index = random.nextInt(i + 1);

                //hoán đổi giá trị giữa vị trị i và vị trí ngẫu nhiên 'index'
                int temp = array[index];
                array[index] = array[i];
                array[i] = temp;
            }
        }
    }
}
