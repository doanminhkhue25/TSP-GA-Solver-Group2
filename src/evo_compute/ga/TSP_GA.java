package evo_compute.ga;
import java.util.*;
import java.io.*;

import java.util.ArrayList;
import java.util.List;

public class TSP_GA {
    private static int[][] COST_MATRIX;
    private static int NUM_CITIES; //Số thành phố (Chiều dài chuỗi x_i)
    private static final int POPULATION_SIZE = 50; // Kích thước quần thể
    private static final int GENERATIONS = 500; // Số thế hệ (Số lần lặp - Điều kiện dừng)
    private static final double MUTATION_RATE = 0.3; //Tỉ lệ đột biến

    //Tỉ lệ lai ghép ở code này là 100% nên ko thêm tham số tỉ lệ ghép nữa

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
    }

    // Read data
    private static void loadTSPFile(String filepath) {
        try {
            Scanner scanner = new Scanner(new File(filepath));
            boolean readingCoords = false;
            List<double[]> coordsList = new ArrayList<>();

            while (scanner.hasNextLine()) {
                String line = scanner.nextLine().trim();
                if (line.startsWith("DIMENSION")) {
                    // Tự động nhận diện số thành phố
                    NUM_CITIES = Integer.parseInt(line.split(":")[1].trim());
                } else if (line.equals("NODE_COORD_SECTION")) {
                    readingCoords = true; // Bắt đầu đọc tọa độ từ dòng tiếp theo
                } else if (line.equals("EOF")) {
                    break; // Kết thúc file
                } else if (readingCoords) {
                    // Tách dòng thành các số, lấy X và Y
                    String[] parts = line.trim().split("\\s+");
                    if (parts.length >= 3) {
                        double x = Double.parseDouble(parts[1]);
                        double y = Double.parseDouble(parts[2]);
                        coordsList.add(new double[]{x, y});
                    }
                }
            }
            scanner.close();

            // TỰ ĐỘNG XÂY DỰNG MA TRẬN CHI PHÍ
            COST_MATRIX = new int[NUM_CITIES][NUM_CITIES];
            for (int i = 0; i < NUM_CITIES; i++) {
                for (int j = 0; j < NUM_CITIES; j++) {
                    double dx = coordsList.get(i)[0] - coordsList.get(j)[0];
                    double dy = coordsList.get(i)[1] - coordsList.get(j)[1];
                    // Tính khoảng cách Euclid và làm tròn thành số nguyên (Theo chuẩn TSPLIB)
                    COST_MATRIX[i][j] = (int) Math.round(Math.sqrt(dx * dx + dy * dy));
                }
            }
            System.out.println("Đã tải thành công file dữ liệu. Số thành phố: " + NUM_CITIES);
        } catch (Exception e) {
            System.out.println("Lỗi khi đọc file: " + e.getMessage());
        }
    }

    //===== MAIN =====
    public static void main(String[] args) {
        // Tải dữ liệu
        loadTSPFile("C:\\Users\\ASUS\\IdeaProjects\\EC\\src\\data\\a280.tsp");

        // BƯỚC 1: Khởi tạo quần thể ban đầu
        List<Individual> population = initializePopulation();
        int currentGeneration = 0; // Khởi tạo thế hệ đầu tiền

        // BƯỚC 2: Tính chi phí để đánh giá cá thể
        // (Thực tế cost đã được tính tự động trong constructor của Individual).

        // BƯỚC 5: Kiểm tra điều kiện dừng (lặp cho đến khi đạt số thế hệ tối đa)
        while (currentGeneration < GENERATIONS) {

            // BƯỚC 3: Sinh quần thể con
             List<Individual> offspringPopulation = new ArrayList<>();

            while (offspringPopulation.size() < POPULATION_SIZE) {
                // 3.1 Chọn cha mẹ theo hình thức giao đấu (Tournament)
                Individual parent1 = tournamentSelection(population);
                Individual parent2 = tournamentSelection(population);

                // 3.2 Lai ghép (Cycle Crossover)
                int[] childChromosome = cycleCrossover(parent1.chromosome, parent2.chromosome);

                // 3.3 Đột biến (Swap Mutation)
                if (Math.random() < MUTATION_RATE) {
                    swapMutation(childChromosome);
                }
                // 3.4 Nạp cá thể mới vào quần thể con
                offspringPopulation.add(new Individual(childChromosome));
            }

            //BƯỚC 4: Chọn lọc Elitism (Gộp cha mẹ + con cái, lấy Top cá thể tốt nhất)
            List<Individual> combinedPopulation = new ArrayList<>();
            combinedPopulation.addAll(population);
            combinedPopulation.addAll(offspringPopulation);

            // Sắp xếp toàn bộ 100 cá thể từ tốt đến tệ (dựa trên cost)
            Collections.sort(combinedPopulation);

            // Chọn ra đúng POPULATION_SIZE (50) cá thể đứng đầu để làm quần thể cho thế hệ mới
            population = new ArrayList<>(combinedPopulation.subList(0, POPULATION_SIZE));

            currentGeneration++;
        }

        // Sau khi kết thúc vòng lặp, cá thể tốt nhất toàn cục sẽ nằm ở vị trí đầu tiên của quần thể cuối cùng
        Individual bestGlobal = population.get(0);

        System.out.println("--- XẤP XỈ KẾT QUẢ TỐT NHẤT SAU " + GENERATIONS + " THẾ HỆ ---");
        System.out.print("Hành trình: ");
        for (int city : bestGlobal.chromosome) {
            System.out.print((city + 1) + " -> "); // Cộng 1 để in ra đúng số thứ tự thành phố 1-9
        }
        System.out.println((bestGlobal.chromosome[0] + 1)); // in thành phố bắt đầu để kết thúc chu trình
        System.out.println("Chi phí (Cost): " + bestGlobal.cost);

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
/*Dù không đảm bảo 100%, nhưng có thể tinh chỉnh các tham số (Hyperparameters) để thuật toán chạy ổn định hơn:

1. Tăng Tỉ lệ Đột biến (MUTATION_RATE): Nâng từ 0.1 lên 0.2 hoặc 0.3. Đột biến chính là chìa khóa duy nhất giúp thuật toán "nhảy" ra khỏi thung lũng cục bộ để tìm kiếm các vùng đất mới.

2. Giảm Kích thước Giao đấu (Tournament Size): Trong hàm tournamentSelection, hãy thử đổi vòng lặp for (int i = 0; i < 3; i++) thành i < 2. Việc này giúp giảm bớt lợi thế tuyệt đối của kẻ mạnh, cho phép những cá thể yếu hơn (nhưng biết đâu mang những đoạn gen tiềm năng) có cơ hội sinh sản.

3. Tăng Số lượng Quần thể (POPULATION_SIZE): Thử nâng lên 100. Quần thể càng đông, độ đa dạng càng lớn, phủ sóng không gian tìm kiếm rộng hơn ngay từ đầu.*/
