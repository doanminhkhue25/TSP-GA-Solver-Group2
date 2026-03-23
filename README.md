# Evolutionary Computing - Genetic Algorithm for TSP
Triển khai thuật toán **Di truyền (Genetic Algorithm - GA)** để giải quyết bài toán **Người bán hàng (Traveling Salesperson Problem - TSP)** bằng ngôn ngữ **Java**. Chương trình có khả năng đọc các file dữ liệu chuẩn .tsp (TSPLIB), tính toán ma trận chi phí và tìm kiếm lộ trình tối ưu.

# Cấu trúc Thư mục
 ## src/data: 
 - Chứa 37 file dữ liệu đầu vào có định dạng .tsp (ví dụ: berlin52.tsp, eil51.tsp). Đây là nguồn dữ liệu để thuật toán chạy thử nghiệm.

 ## src/sample:

### TSP_GA.java: 
- Phiên bản đơn giản, minh họa cách thức hoạt động của GA trên một file dữ liệu cụ thể. Phù hợp để hiểu luồng xử lý cơ bản.

## src/run_multi_files: Bộ mã nguồn hoàn chỉnh, hỗ trợ xử lý hàng loạt file:

### Individual.java: 
- Định nghĩa đối tượng cá thể trong quần thể (chứa nhiễm sắc thể và giá trị thích nghi).

### ReadFileTSP.java: 
- Hỗ trợ đọc Metadata và tính toán ma trận chi phí từ tọa độ (EUC_2D, GEO, ATT) hoặc ma trận có sẵn (EXPLICIT).

### RunGA_TSP.java: 
- Lớp điều khiển chính (Main class), thực hiện quét toàn bộ thư mục data và chạy thuật toán GA cho từng file.

# Kết quả đầu ra đối với phần chạy nhiều files
Chương trình sẽ in ra màn hình:
- Tên file đang xử lý.
- Lộ trình tốt nhất tìm được (Ví dụ: 1 -> 5 -> 3 -> ... -> 1).
- Tổng chi phí (Cost) nhỏ nhất.
- Thời gian thực thi của thuật toán tính theo miligiây (ms).

# Các tham số được sử dụng (có thể điều chỉnh để tối ưu kết quả)

- POPULATION_SIZE: Kích thước quần thể (Mặc định: 50).
- GENERATIONS: Số thế hệ tối đa (Mặc định: 500).
- MUTATION_RATE: Tỉ lệ đột biến (Mặc định: 0.1).
- Tỉ lệ lai ghép không được khai bao trong chương trình này, việc lai ghép được mặc định là 100%.
