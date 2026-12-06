/* =====================================================================
   CareerPath Booking Portal - Database SQL Server
   ---------------------------------------------------------------------
   Cách chạy : mở file trong SSMS rồi bấm Execute (F5), hoặc:
               sqlcmd -S .\SQLEXPRESS -E -C -f 65001 -i database\database.sql
   LƯU Ý     : script XÓA và TẠO LẠI 6 bảng trong database CareerPathBooking,
               chạy lại là mất dữ liệu cũ (quay về dữ liệu mẫu).
   Quy ước   : tên bảng/cột PascalCase đúng như đề bài. Spring Boot dùng
               PhysicalNamingStrategyStandardImpl để giữ nguyên tên này.

   Các cột THÊM so với bảng tối thiểu của đề (lý do):
     - ConsultationPackages.ConsultantId : đề yêu cầu gói có "Chuyên viên phụ trách" (MVC-04)
     - ConsultationPackages.CreatedDate  : sắp xếp/hiển thị "gói tư vấn mới" (QUERY-02, WEB-01)
     - Consultants.Avatar                : ảnh chuyên viên ở trang chủ
     - Consultants.Username              : liên kết tài khoản CONSULTANT để xem lịch của mình (GĐ2)
     - Bookings.FullName/Email/Phone     : thông tin liên hệ trên form đặt lịch (MVC-05)
     - Bookings.Attachment               : file minh chứng upload (MVC-05)
     - Bookings.Username cho phép NULL   : GĐ1 chưa có đăng nhập; từ GĐ2 bắt buộc đăng nhập
   ===================================================================== */

SET NOCOUNT ON;
GO

/* ---------------------------------------------------------------------
   0. Tạo database
   --------------------------------------------------------------------- */
IF DB_ID(N'CareerPathBooking') IS NULL
    CREATE DATABASE CareerPathBooking;
GO

USE CareerPathBooking;
GO

SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
GO

/* ---------------------------------------------------------------------
   1. Xóa bảng cũ (bảng con trước, bảng cha sau để không vướng khóa ngoại)
   --------------------------------------------------------------------- */
DROP TABLE IF EXISTS dbo.BookingDetails;
DROP TABLE IF EXISTS dbo.Bookings;
DROP TABLE IF EXISTS dbo.ConsultationPackages;
DROP TABLE IF EXISTS dbo.Consultants;
DROP TABLE IF EXISTS dbo.Accounts;
DROP TABLE IF EXISTS dbo.ConsultationCategories;
GO

/* ---------------------------------------------------------------------
   2. Tạo bảng
   --------------------------------------------------------------------- */

-- Loại tư vấn
CREATE TABLE dbo.ConsultationCategories (
    Id   NVARCHAR(20)  NOT NULL,
    Name NVARCHAR(100) NOT NULL,
    CONSTRAINT PK_ConsultationCategories PRIMARY KEY (Id),
    CONSTRAINT UQ_ConsultationCategories_Name UNIQUE (Name)
);
GO

-- Tài khoản
CREATE TABLE dbo.Accounts (
    Username NVARCHAR(50)  NOT NULL,
    Password NVARCHAR(100) NOT NULL,   -- chuỗi BCrypt (60 ký tự), không lưu mật khẩu thô
    Fullname NVARCHAR(100) NOT NULL,
    Email    NVARCHAR(100) NOT NULL,
    Role     NVARCHAR(20)  NOT NULL CONSTRAINT DF_Accounts_Role   DEFAULT N'STUDENT',
    Active   BIT           NOT NULL CONSTRAINT DF_Accounts_Active DEFAULT 1,
    CONSTRAINT PK_Accounts PRIMARY KEY (Username),
    CONSTRAINT UQ_Accounts_Email UNIQUE (Email),
    CONSTRAINT CK_Accounts_Role CHECK (Role IN (N'ADMIN', N'CONSULTANT', N'STUDENT'))
);
GO

-- Chuyên viên tư vấn
CREATE TABLE dbo.Consultants (
    Id        INT IDENTITY(1,1) NOT NULL,
    FullName  NVARCHAR(100) NOT NULL,
    Email     NVARCHAR(100) NOT NULL,
    Specialty NVARCHAR(100) NULL,
    Avatar    NVARCHAR(255) NULL,      -- link ảnh hoặc tên file; NULL thì giao diện hiện chữ viết tắt
    Active    BIT           NOT NULL CONSTRAINT DF_Consultants_Active DEFAULT 1,
    Username  NVARCHAR(50)  NULL,      -- tài khoản đăng nhập của chuyên viên (nếu có)
    CONSTRAINT PK_Consultants PRIMARY KEY (Id),
    CONSTRAINT UQ_Consultants_Email UNIQUE (Email),
    CONSTRAINT FK_Consultants_Accounts FOREIGN KEY (Username) REFERENCES dbo.Accounts (Username)
);
GO
-- Một tài khoản chỉ gắn với tối đa một chuyên viên (bỏ qua các dòng NULL)
CREATE UNIQUE INDEX UX_Consultants_Username ON dbo.Consultants (Username) WHERE Username IS NOT NULL;
GO

-- Gói tư vấn
CREATE TABLE dbo.ConsultationPackages (
    Id           INT IDENTITY(1,1) NOT NULL,
    Name         NVARCHAR(150) NOT NULL,
    Image        NVARCHAR(255) NULL,
    Price        FLOAT         NOT NULL,
    Duration     INT           NOT NULL,   -- phút
    Description  NVARCHAR(500) NULL,
    Active       BIT           NOT NULL CONSTRAINT DF_ConsultationPackages_Active DEFAULT 1,
    CreatedDate  DATE          NOT NULL CONSTRAINT DF_ConsultationPackages_CreatedDate DEFAULT CAST(GETDATE() AS DATE),
    CategoryId   NVARCHAR(20)  NOT NULL,
    ConsultantId INT           NULL,       -- chuyên viên phụ trách chính
    CONSTRAINT PK_ConsultationPackages PRIMARY KEY (Id),
    CONSTRAINT FK_ConsultationPackages_Categories  FOREIGN KEY (CategoryId)   REFERENCES dbo.ConsultationCategories (Id),
    CONSTRAINT FK_ConsultationPackages_Consultants FOREIGN KEY (ConsultantId) REFERENCES dbo.Consultants (Id),
    CONSTRAINT CK_ConsultationPackages_Price    CHECK (Price >= 0),
    CONSTRAINT CK_ConsultationPackages_Duration CHECK (Duration > 0)
);
GO
CREATE INDEX IX_ConsultationPackages_CategoryId   ON dbo.ConsultationPackages (CategoryId);
CREATE INDEX IX_ConsultationPackages_ConsultantId ON dbo.ConsultationPackages (ConsultantId);
GO

-- Lịch đặt (phần đầu)
CREATE TABLE dbo.Bookings (
    Id          BIGINT IDENTITY(1,1) NOT NULL,
    Username    NVARCHAR(50)  NULL,       -- người đặt (NULL = đặt khi chưa đăng nhập, chỉ có ở GĐ1)
    FullName    NVARCHAR(100) NOT NULL,
    Email       NVARCHAR(100) NOT NULL,
    Phone       NVARCHAR(15)  NOT NULL,
    BookingDate DATE          NOT NULL CONSTRAINT DF_Bookings_BookingDate DEFAULT CAST(GETDATE() AS DATE),
    Status      NVARCHAR(30)  NOT NULL CONSTRAINT DF_Bookings_Status DEFAULT N'NEW',
    Note        NVARCHAR(255) NULL,
    Attachment  NVARCHAR(255) NULL,       -- tên file minh chứng đã upload
    CONSTRAINT PK_Bookings PRIMARY KEY (Id),
    CONSTRAINT FK_Bookings_Accounts FOREIGN KEY (Username) REFERENCES dbo.Accounts (Username),
    CONSTRAINT CK_Bookings_Status CHECK (Status IN (N'NEW', N'CONFIRMED', N'DONE', N'CANCELLED')),
    CONSTRAINT CK_Bookings_Phone  CHECK (LEN(Phone) BETWEEN 10 AND 11 AND Phone NOT LIKE N'%[^0-9]%')
);
GO
CREATE INDEX IX_Bookings_Username ON dbo.Bookings (Username);
GO

-- Chi tiết lịch đặt: mỗi dòng là một gói tư vấn trong lịch đặt
CREATE TABLE dbo.BookingDetails (
    Id            BIGINT IDENTITY(1,1) NOT NULL,
    BookingId     BIGINT       NOT NULL,
    PackageId     INT          NOT NULL,
    ConsultantId  INT          NOT NULL,
    Price         FLOAT        NOT NULL,   -- giá tại thời điểm đặt (gói đổi giá sau này không ảnh hưởng)
    PreferredDate DATE         NOT NULL,
    PreferredTime NVARCHAR(20) NOT NULL,
    Paid          BIT          NOT NULL CONSTRAINT DF_BookingDetails_Paid DEFAULT 0,
    CONSTRAINT PK_BookingDetails PRIMARY KEY (Id),
    -- Xóa lịch đặt thì xóa luôn chi tiết của nó
    CONSTRAINT FK_BookingDetails_Bookings    FOREIGN KEY (BookingId)    REFERENCES dbo.Bookings (Id) ON DELETE CASCADE,
    CONSTRAINT FK_BookingDetails_Packages    FOREIGN KEY (PackageId)    REFERENCES dbo.ConsultationPackages (Id),
    CONSTRAINT FK_BookingDetails_Consultants FOREIGN KEY (ConsultantId) REFERENCES dbo.Consultants (Id),
    CONSTRAINT CK_BookingDetails_Price CHECK (Price >= 0)
);
GO
CREATE INDEX IX_BookingDetails_BookingId    ON dbo.BookingDetails (BookingId);
CREATE INDEX IX_BookingDetails_PackageId    ON dbo.BookingDetails (PackageId);
CREATE INDEX IX_BookingDetails_ConsultantId ON dbo.BookingDetails (ConsultantId);
GO

/* ---------------------------------------------------------------------
   3. Dữ liệu mẫu
   Ngày tính theo ngày chạy script (@Today) để lịch "sắp tới" luôn nằm ở tương lai.
   Tài khoản mẫu: mật khẩu đăng nhập đều là 123456.
   Trong bảng lưu chuỗi BCrypt của "123456" (@Pwd), không lưu mật khẩu thô (GĐ2).
   --------------------------------------------------------------------- */
DECLARE @Today DATE = CAST(GETDATE() AS DATE);
DECLARE @Pwd NVARCHAR(100) = N'$2a$10$x52d3JxXabigBjA4wjX0kuPGV7mwKLhoRtbAUZSQjURdzV8lyvQ2i';

INSERT INTO dbo.ConsultationCategories (Id, Name) VALUES
    (N'CAREER',   N'Định hướng nghề nghiệp'),
    (N'STUDY',    N'Học tập & du học'),
    (N'SKILL',    N'Kỹ năng sự nghiệp'),
    (N'PERSONAL', N'Phát triển bản thân');

INSERT INTO dbo.Accounts (Username, Password, Fullname, Email, Role, Active) VALUES
        (N'admin',    @Pwd,     N'Quản trị viên',     N'admin@careerpath.vn',        N'ADMIN',      1),
    (N'tuan',     @Pwd,     N'Nguyễn Anh Tuấn',   N'tuan.nguyen@careerpath.vn',  N'CONSULTANT', 1),
    (N'nguyen',   @Pwd,     N'Trần Hà Nguyên',    N'nguyen.tran@careerpath.vn',  N'CONSULTANT', 1),
    (N'minhlinh', @Pwd,     N'Nguyễn Minh Linh',  N'minhlinh@student.edu.vn',    N'STUDENT',    1),
    (N'khoa',     @Pwd,     N'Lê Minh Khoa',      N'khoa.le@student.edu.vn',     N'STUDENT',    1),
    (N'mai',      @Pwd,     N'Trần Thị Mai',      N'mai.tran@student.edu.vn',    N'STUDENT',    1),
    (N'locked',   @Pwd,     N'Tài khoản bị khóa', N'locked@student.edu.vn',      N'STUDENT',    0);

-- Id tự tăng: 1..6
INSERT INTO dbo.Consultants (FullName, Email, Specialty, Avatar, Active, Username) VALUES
    (N'Nguyễn Anh Tuấn', N'tuan.nguyen@careerpath.vn', N'Chiến lược nghề nghiệp',
        N'https://images.unsplash.com/photo-1560250097-0b93528c311a?auto=format&fit=crop&w=500&q=80', 1, N'tuan'),
    (N'Trần Hà Nguyên',  N'nguyen.tran@careerpath.vn', N'Du học & học bổng',
        N'https://images.unsplash.com/photo-1580489944761-15a19d654956?auto=format&fit=crop&w=500&q=80', 1, N'nguyen'),
    (N'Phạm Minh Quân',  N'quan.pham@careerpath.vn',   N'Tâm lý & phát triển bản thân',
        N'https://images.unsplash.com/photo-1500648767791-00dcc994a43e?auto=format&fit=crop&w=500&q=80', 1, NULL),
    (N'Lê Phương Linh',  N'linh.le@careerpath.vn',     N'Kỹ năng phỏng vấn',
        N'https://images.unsplash.com/photo-1573496359142-b8d87734a5a2?auto=format&fit=crop&w=500&q=80', 1, NULL),
    (N'Võ Thanh Hằng',   N'hang.vo@careerpath.vn',     N'Kỹ năng học tập & CV',     NULL, 1, NULL),
    (N'Đặng Quốc Bảo',   N'bao.dang@careerpath.vn',    N'Nghề nghiệp ngành CNTT',   NULL, 1, NULL);

-- Id tự tăng: 1..12 (gói 9 đang ngừng hoạt động để kiểm tra hiển thị trạng thái)
INSERT INTO dbo.ConsultationPackages (Name, Image, Price, Duration, Description, Active, CreatedDate, CategoryId, ConsultantId) VALUES
    (N'La bàn sự nghiệp của bạn',
        N'https://images.unsplash.com/photo-1521737711867-e3b97375f902?auto=format&fit=crop&w=760&q=80',
        450000, 60, N'Đánh giá điểm mạnh, sở thích và giá trị nghề nghiệp để vẽ lộ trình 1-3 năm phù hợp với bạn.',
        1, DATEADD(DAY, -60, @Today), N'CAREER', 1),
    (N'Chọn ngành đúng ngay từ đầu',
        N'https://images.unsplash.com/photo-1523240795612-9a054b0db644?auto=format&fit=crop&w=760&q=80',
        350000, 45, N'Dành cho học sinh lớp 12 và sinh viên năm nhất đang phân vân chọn ngành, chọn trường.',
        1, DATEADD(DAY, -45, @Today), N'CAREER', 1),
    (N'Lộ trình nghề IT cho sinh viên',
        N'https://images.unsplash.com/photo-1434030216411-0b793f4b4173?auto=format&fit=crop&w=760&q=80',
        500000, 60, N'Phân biệt các vị trí Backend, Frontend, Tester, Data; kỹ năng cần có và cách chuẩn bị thực tập.',
        1, DATEADD(DAY, -25, @Today), N'CAREER', 6),
    (N'Chinh phục học bổng mơ ước',
        N'https://images.unsplash.com/photo-1434030216411-0b793f4b4173?auto=format&fit=crop&w=760&q=80',
        600000, 75, N'Chọn học bổng phù hợp, viết bài luận cá nhân và chuẩn bị hồ sơ xin học bổng.',
        1, DATEADD(DAY, -50, @Today), N'STUDY', 2),
    (N'Du học Úc - Canada từ A đến Z',
        N'https://images.unsplash.com/photo-1523240795612-9a054b0db644?auto=format&fit=crop&w=760&q=80',
        750000, 90, N'Chọn quốc gia, trường, ngành học; tài chính, visa và cuộc sống du học sinh.',
        1, DATEADD(DAY, -20, @Today), N'STUDY', 2),
    (N'Kế hoạch học tập hiệu quả',
        N'https://images.unsplash.com/photo-1434030216411-0b793f4b4173?auto=format&fit=crop&w=760&q=80',
        250000, 30, N'Xây dựng thời khóa biểu cá nhân, phương pháp ghi nhớ và ôn thi hiệu quả.',
        1, DATEADD(DAY, -10, @Today), N'STUDY', 5),
    (N'Phỏng vấn tự tin, ghi điểm',
        N'https://images.unsplash.com/photo-1551836022-d5d88e9218df?auto=format&fit=crop&w=760&q=80',
        350000, 45, N'Luyện phỏng vấn thử 1-1, trả lời câu hỏi hành vi và cách đặt câu hỏi ngược lại nhà tuyển dụng.',
        1, DATEADD(DAY, -5, @Today), N'SKILL', 4),
    (N'CV & LinkedIn nổi bật',
        N'https://images.unsplash.com/photo-1521737711867-e3b97375f902?auto=format&fit=crop&w=760&q=80',
        300000, 45, N'Chỉnh sửa CV theo vị trí ứng tuyển và tối ưu hồ sơ LinkedIn để được nhà tuyển dụng chú ý.',
        1, DATEADD(DAY, -3, @Today), N'SKILL', 5),
    (N'Kỹ năng thuyết trình chuyên nghiệp',
        N'https://images.unsplash.com/photo-1551836022-d5d88e9218df?auto=format&fit=crop&w=760&q=80',
        400000, 60, N'Cấu trúc bài thuyết trình, ngôn ngữ cơ thể và cách xử lý câu hỏi khó.',
        0, DATEADD(DAY, -30, @Today), N'SKILL', 4),
    (N'Thấu hiểu mình, vững bước đi',
        N'https://images.unsplash.com/photo-1529156069898-49953e39b3ac?auto=format&fit=crop&w=760&q=80',
        400000, 60, N'Khám phá tính cách, giá trị sống và đặt mục tiêu cá nhân rõ ràng.',
        1, DATEADD(DAY, -40, @Today), N'PERSONAL', 3),
    (N'Quản lý áp lực mùa thi',
        N'https://images.unsplash.com/photo-1529156069898-49953e39b3ac?auto=format&fit=crop&w=760&q=80',
        280000, 45, N'Nhận diện căng thẳng, kỹ thuật thư giãn và cân bằng giữa học tập với nghỉ ngơi.',
        1, DATEADD(DAY, -12, @Today), N'PERSONAL', 3),
    (N'Xây dựng thói quen tích cực',
        N'https://images.unsplash.com/photo-1523240795612-9a054b0db644?auto=format&fit=crop&w=760&q=80',
        900000, 120, N'Chương trình chuyên sâu: xây dựng thói quen, quản lý thời gian và duy trì động lực dài hạn.',
        1, DATEADD(DAY, -1, @Today), N'PERSONAL', 3);

-- Id tự tăng: 1..8 (booking 7 là khách đặt khi chưa đăng nhập)
INSERT INTO dbo.Bookings (Username, FullName, Email, Phone, BookingDate, Status, Note, Attachment) VALUES
    (N'minhlinh', N'Nguyễn Minh Linh', N'minhlinh@student.edu.vn', N'0901234567', DATEADD(DAY, -40, @Today), N'DONE',      N'Muốn tìm hướng đi sau khi tốt nghiệp', NULL),
    (N'khoa',     N'Lê Minh Khoa',     N'khoa.le@student.edu.vn',  N'0912345678', DATEADD(DAY, -30, @Today), N'DONE',      NULL, NULL),
    (N'minhlinh', N'Nguyễn Minh Linh', N'minhlinh@student.edu.vn', N'0901234567', DATEADD(DAY, -20, @Today), N'CONFIRMED', N'Chuẩn bị phỏng vấn thực tập', NULL),
    (N'mai',      N'Trần Thị Mai',     N'mai.tran@student.edu.vn', N'0987654321', DATEADD(DAY, -15, @Today), N'CANCELLED', N'Trùng lịch thi', NULL),
    (N'khoa',     N'Lê Minh Khoa',     N'khoa.le@student.edu.vn',  N'0912345678', DATEADD(DAY, -7,  @Today), N'CONFIRMED', NULL, NULL),
    (N'mai',      N'Trần Thị Mai',     N'mai.tran@student.edu.vn', N'0987654321', DATEADD(DAY, -3,  @Today), N'NEW',       N'Quan tâm du học Canada', NULL),
    (NULL,        N'Phạm Thu Hà',      N'thuha.pham@gmail.com',    N'03312345678', DATEADD(DAY, -1, @Today), N'NEW',       N'Đặt lịch khi chưa có tài khoản', NULL),
    (N'minhlinh', N'Nguyễn Minh Linh', N'minhlinh@student.edu.vn', N'0901234567', @Today,                    N'NEW',       NULL, NULL);

INSERT INTO dbo.BookingDetails (BookingId, PackageId, ConsultantId, Price, PreferredDate, PreferredTime, Paid) VALUES
    (1, 1,  1, 450000, DATEADD(DAY, -38, @Today), N'09:00-10:00', 1),
    (1, 10, 3, 400000, DATEADD(DAY, -36, @Today), N'14:00-15:00', 1),
    (2, 4,  2, 600000, DATEADD(DAY, -27, @Today), N'10:00-11:00', 1),
    (3, 7,  4, 350000, DATEADD(DAY,  3, @Today),  N'15:00-16:00', 1),
    (3, 8,  5, 300000, DATEADD(DAY,  3, @Today),  N'16:00-17:00', 0),
    (4, 2,  1, 350000, DATEADD(DAY, -12, @Today), N'08:00-09:00', 0),
    (5, 1,  1, 450000, DATEADD(DAY,  5, @Today),  N'09:00-10:00', 1),
    (6, 5,  2, 750000, DATEADD(DAY,  7, @Today),  N'10:00-11:00', 0),
    (6, 11, 3, 280000, DATEADD(DAY,  8, @Today),  N'14:00-15:00', 0),
    (7, 7,  4, 350000, DATEADD(DAY, 10, @Today),  N'19:00-20:00', 0),
    (8, 1,  1, 450000, DATEADD(DAY, 14, @Today),  N'09:00-10:00', 0),
    (8, 6,  5, 250000, DATEADD(DAY, 14, @Today),  N'10:00-11:00', 0);
GO

/* ---------------------------------------------------------------------
   4. Kiểm tra nhanh: số dòng mỗi bảng
   --------------------------------------------------------------------- */
SELECT N'ConsultationCategories' AS TableName, COUNT(*) AS Total FROM dbo.ConsultationCategories
UNION ALL SELECT N'Accounts',             COUNT(*) FROM dbo.Accounts
UNION ALL SELECT N'Consultants',          COUNT(*) FROM dbo.Consultants
UNION ALL SELECT N'ConsultationPackages', COUNT(*) FROM dbo.ConsultationPackages
UNION ALL SELECT N'Bookings',             COUNT(*) FROM dbo.Bookings
UNION ALL SELECT N'BookingDetails',       COUNT(*) FROM dbo.BookingDetails;
GO
