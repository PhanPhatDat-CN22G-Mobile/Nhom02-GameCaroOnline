# Welcome to Caro Online Game Java Socket Multi Client-Server 

Donate? Muốn hỗ trợ mình 1 ly cafe <3  
Liên hệ qua Gmail: **datpp1572@ut.edu.vn**

## 0. Giới thiệu

Đây là bài giữa kỳ môn **Lập trình mạng**, nhóm em xây dựng **Mini Game Cờ Caro Online** theo mô hình **Multi Client–Server** sử dụng **Socket**.  
Chương trình hỗ trợ đăng ký/đăng nhập tài khoản, ghép cặp chơi, chơi Caro theo lượt, chat trong phòng và các chức năng thống kê – xếp hạng theo yêu cầu đề bài.

## 1. Yêu cầu

<img src="./screenshots/Nhom02-GameCaroOnline-debai.jpg" style="width:600px;"/>

- Nhằm cải thiện trải nghiệm người dùng, nhóm mình đã tách riêng chức năng tìm trận/ghép cặp và chức năng xem trận để người chơi chủ động lựa chọn. Hiện tại, các chức năng này đã được triển khai đầy đủ trong hệ thống.

## 2. Cài đặt

Hướng dẫn setup:
- Cài mysql (mình dùng xampp), IDE (mình dùng IntelliJ IDEA 2025.1.1.1)
- Thêm cơ sở dữ liệu [src/Server/DB/carodb.sql](src/Server/DB/carodb.sql) vào mysql, đặt tên csdl là "carodb"
- Chạy Server [src/Server/RunServer.java](src/Server/RunServer.java) mặc định sẽ chạy ở port  5056
- Chạy Client [src/Client/RunClient.java](src/Client/RunClient.java)
- Giao diện Connect Server hiện lên. Nhập IP, port tới Server (mặc định mình đã ghi sẵn ip server local rồi)
- Ấn Kết nối và Chơi

## 3. Screenshots

### Server

#### - Admin Console

<img src="./screenshots/Nhom02-GameCaroOnline-admin.jpg" style="width:600px;"/>

### Client

#### - Connect to server

<img src="./screenshots/Nhom02-GameCaroOnline-connect-server.jpg" style="width:200px;"/>

#### - Login

<img src="./screenshots/Nhom02-GameCaroOnline-login.jpg" style="width:250px;"/>

#### - Signup

<img src="./screenshots/Nhom02-GameCaroOnline-signup.jpg" style="width:350px;"/>

#### - Select custom avatar

<img src="./screenshots/Nhom02-GameCaroOnline-choose-avatar.jpg" style="width:350px;"/>

#### - Main menu

<img src="./screenshots/Nhom02-GameCaroOnline-main-menu.jpg" style="width:350px;"/>

#### - Profile

<img src="./screenshots/Nhom02-GameCaroOnline-profile.jpg" style="width:250px;"/>

#### - Find game match

<img src="./screenshots/Nhom02-GameCaroOnline-find-match.jpg" style="width:350px;"/>

#### - Pair game match

<img src="./screenshots/Nhom02-GameCaroOnline-pair-match.jpg" style="width:350px;"/>

#### - In-game Caro

<img src="./screenshots/Nhom02-GameCaroOnline-ingame.jpg" style="width:600px;"/>

#### - In-game Caro right panel

<img src="./screenshots/Nhom02-GameCaroOnline-ingame-infopane.jpg" style="width:200px;"/>

#### - GameplayInterface

<img src="./screenshots/Nhom02-GameCaroOnline-GamePlayInterface.jpg" style="width:600px;"/>

#### - MultiClient-FindMatch

<img src="./screenshots/Nhom02-GameCaroOnline-MultiClient-FindMatch.jpg" style="width:600px;"/>

#### - MultiClient In-game

<img src="./screenshots/Nhom02-GameCaroOnline-MultiClient-In-game.jpg" style="width:600px;"/>
