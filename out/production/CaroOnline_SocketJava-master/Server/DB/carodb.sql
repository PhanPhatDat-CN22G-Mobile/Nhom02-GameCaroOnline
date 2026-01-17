-- --------------------------------------------------------
-- Host:                         127.0.0.1
-- Server version:               10.5.5-MariaDB - mariadb.org binary distribution
-- Server OS:                    Win64
-- HeidiSQL Version:             11.0.0.5919
-- --------------------------------------------------------

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET NAMES utf8 */;
/*!50503 SET NAMES utf8mb4 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;


-- Dumping database structure for carodb
CREATE DATABASE IF NOT EXISTS `carodb` /*!40100 DEFAULT CHARACTER SET utf8 COLLATE utf8_unicode_ci */;
USE `carodb`;

-- Dumping structure for table carodb.gamematch
CREATE TABLE IF NOT EXISTS `gamematch` (
  `ID` int(11) NOT NULL AUTO_INCREMENT,
  `PlayerID1` int(11) NOT NULL,
  `PlayerID2` int(11) NOT NULL,
  `WinnerID` int(11) DEFAULT NULL,
  `PlayTime` int(11) NOT NULL,
  `TotalMove` int(11) NOT NULL,
  `StartedTime` varchar(50) COLLATE utf8_unicode_ci NOT NULL,
  `Chat` varchar(50) COLLATE utf8_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`ID`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8 COLLATE=utf8_unicode_ci;

-- Dumping data for table carodb.gamematch: ~6 rows (approximately)
/*!40000 ALTER TABLE `gamematch` DISABLE KEYS */;
REPLACE INTO `gamematch` (`ID`, `PlayerID1`, `PlayerID2`, `WinnerID`, `PlayTime`, `TotalMove`, `StartedTime`, `Chat`) VALUES
	(1, 1, 2, 1, 10, 15, '2025-12-28T17:22:06.081', NULL),
	(2, 2, 3, 2, 20, 25, '2025-12-28T17:22:06.081', NULL),
	(3, 3, 4, 4, 30, 35, '2025-12-28T17:22:06.081', NULL),
	(4, 1, 4, 4, 40, 45, '2025-12-28T17:22:06.081', NULL),
	(5, 3, 2, 3, 50, 55, '2025-12-28T17:22:06.081', NULL),
	(6, 4, 5, 5, 90, 50, '2025-12-28T17:22:06.081', NULL),
    (7, 11, 12, 11, 119, 18, '2026-01-12T17:00:03.494265', NULL),
    (8, 11, 12, 11, 72, 18, '2026-01-12T17:05:40.493327400', NULL);
/*!40000 ALTER TABLE `gamematch` ENABLE KEYS */;

-- Dumping structure for table carodb.player
CREATE TABLE IF NOT EXISTS `player` (
  `ID` int(11) NOT NULL AUTO_INCREMENT,
  `Email` varchar(50) COLLATE utf8_unicode_ci NOT NULL,
  `Password` varchar(50) COLLATE utf8_unicode_ci NOT NULL,
  `Avatar` varchar(50) COLLATE utf8_unicode_ci NOT NULL DEFAULT '',
  `Name` varchar(50) COLLATE utf8_unicode_ci NOT NULL,
  `Gender` varchar(10) COLLATE utf8_unicode_ci NOT NULL DEFAULT 'Nam',
  `YearOfBirth` int(4) NOT NULL DEFAULT 2000,
  `Score` int(11) NOT NULL DEFAULT 0,
  `MatchCount` int(11) NOT NULL DEFAULT 0,
  `WinCount` int(11) NOT NULL DEFAULT 0,
  `LoseCount` int(11) NOT NULL DEFAULT 0,
  `CurrentStreak` int(11) NOT NULL DEFAULT 0,
  `Rank` int(11) NOT NULL DEFAULT -1,
  `Blocked` tinyint(1) NOT NULL DEFAULT 0,
  PRIMARY KEY (`ID`),
  UNIQUE KEY `UNIQUE` (`Email`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8 COLLATE=utf8_unicode_ci;

-- Dumping data for table carodb.player: ~10 rows (approximately)
/*!40000 ALTER TABLE `player` DISABLE KEYS */;
REPLACE INTO `player` (`ID`, `Email`, `Password`, `Avatar`, `Name`, `Gender`, `YearOfBirth`, `Score`, `MatchCount`, `WinCount`, `LoseCount`, `CurrentStreak`, `Rank`, `Blocked`) VALUES
	(1, '05.phatdat@gmail.com', 'fcea920f7412b5da7be0cf42b8c93759', 'icons8_alien_96px.png', 'PhatDat', 'Nam', 2005, 0, 2, 1, 1, 0, 0, 0),
	(2, 'player.alpha01@gmail.com', 'fcea920f7412b5da7be0cf42b8c93759', 'icons8_jetpack_joyride_96px.png', 'Alpha01', 'Nam', 2001, 0, 3, 1, 2, 0, 0, 0),
	(3, 'player.beta02@gmail.com', 'fcea920f7412b5da7be0cf42b8c93759', 'icons8_iron_man_96px.png', 'Beta02', 'Nữ', 2003, 0, 2, 2, 0, 0, 0, 0),
	(4, 'player.gamma03@gmail.com', 'fcea920f7412b5da7be0cf42b8c93759', 'icons8_iron_man_96px.png', 'Gamma03', 'Nam', 1997, 0, 3, 0, 3, 0, 0, 1),
	(5, 'admin@manager.com', 'fcea920f7412b5da7be0cf42b8c93759', 'icons8_sonic_the_hedgehog_96px.png', 'Admin', 'Nam', 1998, 0, 1, 1, 0, 0, 0, 0),
	(6, 'Yasuo@gmail.com', 'fcea920f7412b5da7be0cf42b8c93759', 'icons8_sonic_the_hedgehog_96px.png', 'Yasuo', 'Nam', 1997, 0, 0, 0, 0, 0, -1, 0),
	(7, 'masteryi@gmail.com', 'fcea920f7412b5da7be0cf42b8c93759', 'icons8_sonic_the_hedgehog_96px.png', 'Master', 'Nam', 1997, 0, 0, 0, 0, 0, -1, 0),
	(8, 'acer@gmail.com', 'fcea920f7412b5da7be0cf42b8c93759', 'icons8_circled_user_male_skin_type_7_96px.png', 'Acer', 'Nam', 1997, 0, 0, 0, 0, 0, -1, 0),
	(9, 'superman@yahoo.com', 'fcea920f7412b5da7be0cf42b8c93759', 'icons8_captain_america_96px.png', 'Alien', 'Nam', 2001, 0, 0, 0, 0, 0, -1, 0),
	(10, 'yes@gmail.com', 'fcea920f7412b5da7be0cf42b8c93759', 'icons8_transformer_96px.png', 'Delta01', 'Nam', 2000, 0, 0, 0, 0, 0, -1, 0),
    (11, '05.phatdat01@gmail.com', 'fcea920f7412b5da7be0cf42b8c93759', 'icons8_crash_bandicoot_96px.png', 'PhatDat01', 'Nam', 2005, 6, 0, 2, 0, 0, -1, 0),
    (12, '05.phatdat02@gmail.com', 'fcea920f7412b5da7be0cf42b8c93759', 'icons8_jetpack_joyride_96px.png', 'PhatDat02', 'Nam', 2005, -4, 0, 0, -2, 0, -1, 0);
/*!40000 ALTER TABLE `player` ENABLE KEYS */;

/*!40101 SET SQL_MODE=IFNULL(@OLD_SQL_MODE, '') */;
/*!40014 SET FOREIGN_KEY_CHECKS=IF(@OLD_FOREIGN_KEY_CHECKS IS NULL, 1, @OLD_FOREIGN_KEY_CHECKS) */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
