package ru.zograr.belguschedule;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

class AuditoriumLinks {
    // DATA: room, group/building display, url, buildingNumber, buildingName, address, auditoryId
    private static final String[][] DATA = {
        {"107", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4599", "1", "Учебный корпус №1", "", "4599"},
        {"112", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4572", "1", "Учебный корпус №1", "", "4572"},
        {"113", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4566", "1", "Учебный корпус №1", "", "4566"},
        {"128", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5746", "1", "Учебный корпус №1", "", "5746"},
        {"129", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5436", "1", "Учебный корпус №1", "", "5436"},
        {"130", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5664", "1", "Учебный корпус №1", "", "5664"},
        {"210", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6995", "1", "Учебный корпус №1", "", "6995"},
        {"213", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6691", "1", "Учебный корпус №1", "", "6691"},
        {"214", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6616", "1", "Учебный корпус №1", "", "6616"},
        {"228а", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8303", "1", "Учебный корпус №1", "", "8303"},
        {"231", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8333", "1", "Учебный корпус №1", "", "8333"},
        {"232-1", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8332", "1", "Учебный корпус №1", "", "8332"},
        {"232-2", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8329", "1", "Учебный корпус №1", "", "8329"},
        {"232-3", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8330", "1", "Учебный корпус №1", "", "8330"},
        {"236-1", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8324", "1", "Учебный корпус №1", "", "8324"},
        {"236-2", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8325", "1", "Учебный корпус №1", "", "8325"},
        {"236-3", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8326", "1", "Учебный корпус №1", "", "8326"},
        {"239-1", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8310", "1", "Учебный корпус №1", "", "8310"},
        {"239-2", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8311", "1", "Учебный корпус №1", "", "8311"},
        {"300", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8342", "1", "Учебный корпус №1", "", "8342"},
        {"301", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8352", "1", "Учебный корпус №1", "", "8352"},
        {"301б спортзал", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8351", "1", "Учебный корпус №1", "", "8351"},
        {"302", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8349", "1", "Учебный корпус №1", "", "8349"},
        {"303 Химия", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8347", "1", "Учебный корпус №1", "", "8347"},
        {"304 Физика", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8348", "1", "Учебный корпус №1", "", "8348"},
        {"305-1", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8346", "1", "Учебный корпус №1", "", "8346"},
        {"305-2", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9526", "1", "Учебный корпус №1", "", "9526"},
        {"305 Биология", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8345", "1", "Учебный корпус №1", "", "8345"},
        {"308", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8344", "1", "Учебный корпус №1", "", "8344"},
        {"308а", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9539", "1", "Учебный корпус №1", "", "9539"},
        {"309 Химия", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8359", "1", "Учебный корпус №1", "", "8359"},
        {"310", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8360", "1", "Учебный корпус №1", "", "8360"},
        {"311", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8361", "1", "Учебный корпус №1", "", "8361"},
        {"312", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8343", "1", "Учебный корпус №1", "", "8343"},
        {"312а", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9540", "1", "Учебный корпус №1", "", "9540"},
        {"313", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8362", "1", "Учебный корпус №1", "", "8362"},
        {"314", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8363", "1", "Учебный корпус №1", "", "8363"},
        {"315", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8341", "1", "Учебный корпус №1", "", "8341"},
        {"316 Физика", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8340", "1", "Учебный корпус №1", "", "8340"},
        {"317", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8364", "1", "Учебный корпус №1", "", "8364"},
        {"318", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8365", "1", "Учебный корпус №1", "", "8365"},
        {"319", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8339", "1", "Учебный корпус №1", "", "8339"},
        {"320", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8366", "1", "Учебный корпус №1", "", "8366"},
        {"321", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8369", "1", "Учебный корпус №1", "", "8369"},
        {"322", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8380", "1", "Учебный корпус №1", "", "8380"},
        {"323", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8379", "1", "Учебный корпус №1", "", "8379"},
        {"327", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8372", "1", "Учебный корпус №1", "", "8372"},
        {"327а", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8373", "1", "Учебный корпус №1", "", "8373"},
        {"403", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8399", "1", "Учебный корпус №1", "", "8399"},
        {"407", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8394", "1", "Учебный корпус №1", "", "8394"},
        {"408", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8393", "1", "Учебный корпус №1", "", "8393"},
        {"412", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8406", "1", "Учебный корпус №1", "", "8406"},
        {"413", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8392", "1", "Учебный корпус №1", "", "8392"},
        {"416", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8408", "1", "Учебный корпус №1", "", "8408"},
        {"423", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8386", "1", "Учебный корпус №1", "", "8386"},
        {"424", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8412", "1", "Учебный корпус №1", "", "8412"},
        {"428", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8418", "1", "Учебный корпус №1", "", "8418"},
        {"430", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8421", "1", "Учебный корпус №1", "", "8421"},
        {"431", "Учебный корпус №1", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8419", "1", "Учебный корпус №1", "", "8419"},
        {"1", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4620", "2", "Учебный корпус №2", "", "4620"},
        {"2-1", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9808", "2", "Учебный корпус №2", "", "9808"},
        {"2-2", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9807", "2", "Учебный корпус №2", "", "9807"},
        {"2-3", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9806", "2", "Учебный корпус №2", "", "9806"},
        {"2-4", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9804", "2", "Учебный корпус №2", "", "9804"},
        {"2-5", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9805", "2", "Учебный корпус №2", "", "9805"},
        {"2-6", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9803", "2", "Учебный корпус №2", "", "9803"},
        {"2", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8502", "2", "Учебный корпус №2", "", "8502"},
        {"3-1", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9502", "2", "Учебный корпус №2", "", "9502"},
        {"3", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4628", "2", "Учебный корпус №2", "", "4628"},
        {"4", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9325", "2", "Учебный корпус №2", "", "9325"},
        {"5", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4636", "2", "Учебный корпус №2", "", "4636"},
        {"6", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4725", "2", "Учебный корпус №2", "", "4725"},
        {"13", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4826", "2", "Учебный корпус №2", "", "4826"},
        {"14", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4907", "2", "Учебный корпус №2", "", "4907"},
        {"15", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4840", "2", "Учебный корпус №2", "", "4840"},
        {"15", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4862", "2", "Учебный корпус №2", "", "4862"},
        {"16", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4906", "2", "Учебный корпус №2", "", "4906"},
        {"18", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4905", "2", "Учебный корпус №2", "", "4905"},
        {"19", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4880", "2", "Учебный корпус №2", "", "4880"},
        {"19", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4892", "2", "Учебный корпус №2", "", "4892"},
        {"252а", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5387", "2", "Учебный корпус №2", "", "5387"},
        {"254", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5370", "2", "Учебный корпус №2", "", "5370"},
        {"257", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5486", "2", "Учебный корпус №2", "", "5486"},
        {"260", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5496", "2", "Учебный корпус №2", "", "5496"},
        {"263", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8511", "2", "Учебный корпус №2", "", "8511"},
        {"265-1", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5593", "2", "Учебный корпус №2", "", "5593"},
        {"269", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5640", "2", "Учебный корпус №2", "", "5640"},
        {"270", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8515", "2", "Учебный корпус №2", "", "8515"},
        {"271", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5651", "2", "Учебный корпус №2", "", "5651"},
        {"273", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5665", "2", "Учебный корпус №2", "", "5665"},
        {"275", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5674", "2", "Учебный корпус №2", "", "5674"},
        {"329", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6067", "2", "Учебный корпус №2", "", "6067"},
        {"332", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6002", "2", "Учебный корпус №2", "", "6002"},
        {"333", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6116", "2", "Учебный корпус №2", "", "6116"},
        {"335", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6149", "2", "Учебный корпус №2", "", "6149"},
        {"336", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6314", "2", "Учебный корпус №2", "", "6314"},
        {"339", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7172", "2", "Учебный корпус №2", "", "7172"},
        {"342", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6587", "2", "Учебный корпус №2", "", "6587"},
        {"347", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7234", "2", "Учебный корпус №2", "", "7234"},
        {"348", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7269", "2", "Учебный корпус №2", "", "7269"},
        {"349", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7240", "2", "Учебный корпус №2", "", "7240"},
        {"350", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7265", "2", "Учебный корпус №2", "", "7265"},
        {"351", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7328", "2", "Учебный корпус №2", "", "7328"},
        {"352", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7261", "2", "Учебный корпус №2", "", "7261"},
        {"432", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7423", "2", "Учебный корпус №2", "", "7423"},
        {"432а", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7425", "2", "Учебный корпус №2", "", "7425"},
        {"433", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7435", "2", "Учебный корпус №2", "", "7435"},
        {"434", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7438", "2", "Учебный корпус №2", "", "7438"},
        {"435", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7448", "2", "Учебный корпус №2", "", "7448"},
        {"436", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7419", "2", "Учебный корпус №2", "", "7419"},
        {"440", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7477", "2", "Учебный корпус №2", "", "7477"},
        {"442", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7479", "2", "Учебный корпус №2", "", "7479"},
        {"442а", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9543", "2", "Учебный корпус №2", "", "9543"},
        {"443", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7490", "2", "Учебный корпус №2", "", "7490"},
        {"450", "Учебный корпус №2", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7543", "2", "Учебный корпус №2", "", "7543"},
        {"0-1", "Учебный корпус №3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9973", "3", "Учебный корпус №3", "", "9973"},
        {"0-2", "Учебный корпус №3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4287", "3", "Учебный корпус №3", "", "4287"},
        {"0-3", "Учебный корпус №3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4296", "3", "Учебный корпус №3", "", "4296"},
        {"0-5", "Учебный корпус №3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9629", "3", "Учебный корпус №3", "", "9629"},
        {"156", "Учебный корпус №3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4182", "3", "Учебный корпус №3", "", "4182"},
        {"162", "Учебный корпус №3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4180", "3", "Учебный корпус №3", "", "4180"},
        {"163", "Учебный корпус №3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4211", "3", "Учебный корпус №3", "", "4211"},
        {"164", "Учебный корпус №3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4186", "3", "Учебный корпус №3", "", "4186"},
        {"166", "Учебный корпус №3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4175", "3", "Учебный корпус №3", "", "4175"},
        {"279", "Учебный корпус №3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4769", "3", "Учебный корпус №3", "", "4769"},
        {"280", "Учебный корпус №3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4680", "3", "Учебный корпус №3", "", "4680"},
        {"282", "Учебный корпус №3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4673", "3", "Учебный корпус №3", "", "4673"},
        {"283", "Учебный корпус №3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4788", "3", "Учебный корпус №3", "", "4788"},
        {"284", "Учебный корпус №3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4653", "3", "Учебный корпус №3", "", "4653"},
        {"288", "Учебный корпус №3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4625", "3", "Учебный корпус №3", "", "4625"},
        {"353", "Учебный корпус №3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4902", "3", "Учебный корпус №3", "", "4902"},
        {"354", "Учебный корпус №3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4856", "3", "Учебный корпус №3", "", "4856"},
        {"356", "Учебный корпус №3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4851", "3", "Учебный корпус №3", "", "4851"},
        {"358", "Учебный корпус №3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4841", "3", "Учебный корпус №3", "", "4841"},
        {"360", "Учебный корпус №3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4834", "3", "Учебный корпус №3", "", "4834"},
        {"457", "Учебный корпус №3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5095", "3", "Учебный корпус №3", "", "5095"},
        {"458", "Учебный корпус №3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5042", "3", "Учебный корпус №3", "", "5042"},
        {"459", "Учебный корпус №3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5100", "3", "Учебный корпус №3", "", "5100"},
        {"460", "Учебный корпус №3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5037", "3", "Учебный корпус №3", "", "5037"},
        {"461", "Учебный корпус №3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5123", "3", "Учебный корпус №3", "", "5123"},
        {"462", "Учебный корпус №3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5022", "3", "Учебный корпус №3", "", "5022"},
        {"463", "Учебный корпус №3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5129", "3", "Учебный корпус №3", "", "5129"},
        {"464", "Учебный корпус №3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5133", "3", "Учебный корпус №3", "", "5133"},
        {"101", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4672", "4", "Учебный корпус №4", "", "4672"},
        {"111", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4810", "4", "Учебный корпус №4", "", "4810"},
        {"115", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4872", "4", "Учебный корпус №4", "", "4872"},
        {"117 м", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5311", "4", "Учебный корпус №4", "", "5311"},
        {"127", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5482", "4", "Учебный корпус №4", "", "5482"},
        {"213", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5666", "4", "Учебный корпус №4", "", "5666"},
        {"301", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9772", "4", "Учебный корпус №4", "", "9772"},
        {"303", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5855", "4", "Учебный корпус №4", "", "5855"},
        {"305", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5901", "4", "Учебный корпус №4", "", "5901"},
        {"307", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5726", "4", "Учебный корпус №4", "", "5726"},
        {"309", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5736", "4", "Учебный корпус №4", "", "5736"},
        {"311", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5739", "4", "Учебный корпус №4", "", "5739"},
        {"313", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5755", "4", "Учебный корпус №4", "", "5755"},
        {"315", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5782", "4", "Учебный корпус №4", "", "5782"},
        {"315", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5898", "4", "Учебный корпус №4", "", "5898"},
        {"323", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5718", "4", "Учебный корпус №4", "", "5718"},
        {"327", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5869", "4", "Учебный корпус №4", "", "5869"},
        {"329", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5872", "4", "Учебный корпус №4", "", "5872"},
        {"331", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9507", "4", "Учебный корпус №4", "", "9507"},
        {"401", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6180", "4", "Учебный корпус №4", "", "6180"},
        {"407", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6019", "4", "Учебный корпус №4", "", "6019"},
        {"411", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6033", "4", "Учебный корпус №4", "", "6033"},
        {"413", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6053", "4", "Учебный корпус №4", "", "6053"},
        {"417", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6069", "4", "Учебный корпус №4", "", "6069"},
        {"419", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6138", "4", "Учебный корпус №4", "", "6138"},
        {"423", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6155", "4", "Учебный корпус №4", "", "6155"},
        {"425", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6167", "4", "Учебный корпус №4", "", "6167"},
        {"510", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6480", "4", "Учебный корпус №4", "", "6480"},
        {"511 арт-терапия", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6241", "4", "Учебный корпус №4", "", "6241"},
        {"512", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6487", "4", "Учебный корпус №4", "", "6487"},
        {"515", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6465", "4", "Учебный корпус №4", "", "6465"},
        {"517", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6249", "4", "Учебный корпус №4", "", "6249"},
        {"518", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6348", "4", "Учебный корпус №4", "", "6348"},
        {"519", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6264", "4", "Учебный корпус №4", "", "6264"},
        {"521", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6276", "4", "Учебный корпус №4", "", "6276"},
        {"523", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6284", "4", "Учебный корпус №4", "", "6284"},
        {"529", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6359", "4", "Учебный корпус №4", "", "6359"},
        {"535", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6381", "4", "Учебный корпус №4", "", "6381"},
        {"537", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6409", "4", "Учебный корпус №4", "", "6409"},
        {"539", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6418", "4", "Учебный корпус №4", "", "6418"},
        {"606", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6561", "4", "Учебный корпус №4", "", "6561"},
        {"607", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6551", "4", "Учебный корпус №4", "", "6551"},
        {"608", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6775", "4", "Учебный корпус №4", "", "6775"},
        {"611", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6574", "4", "Учебный корпус №4", "", "6574"},
        {"612", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6943", "4", "Учебный корпус №4", "", "6943"},
        {"613", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6583", "4", "Учебный корпус №4", "", "6583"},
        {"615", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6599", "4", "Учебный корпус №4", "", "6599"},
        {"625", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6683", "4", "Учебный корпус №4", "", "6683"},
        {"627", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6688", "4", "Учебный корпус №4", "", "6688"},
        {"629", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6694", "4", "Учебный корпус №4", "", "6694"},
        {"631", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6704", "4", "Учебный корпус №4", "", "6704"},
        {"633", "Учебный корпус №4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6708", "4", "Учебный корпус №4", "", "6708"},
        {"Зал аэробики", "Общежитие № 5", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9802", "5", "Общежитие № 5", "", "9802"},
        {"1-2", "Учебный корпус №5", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4176", "5", "Учебный корпус №5", "", "4176"},
        {"1-5", "Учебный корпус №5", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4191", "5", "Учебный корпус №5", "", "4191"},
        {"1-14 спорт зал", "Учебный корпус №5", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4463", "5", "Учебный корпус №5", "", "4463"},
        {"2-2", "Учебный корпус №5", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4644", "5", "Учебный корпус №5", "", "4644"},
        {"2-3", "Учебный корпус №5", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4676", "5", "Учебный корпус №5", "", "4676"},
        {"3-2", "Учебный корпус №5", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4749", "5", "Учебный корпус №5", "", "4749"},
        {"3-4", "Учебный корпус №5", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4804", "5", "Учебный корпус №5", "", "4804"},
        {"401", "Поликлиника • ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра) - поликлиника", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9377", "6", "Поликлиника", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра) - поликлиника", "9377"},
        {"415", "Поликлиника • ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра) - поликлиника", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9378", "6", "Поликлиника", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра) - поликлиника", "9378"},
        {"1-3 (кафедра госпитальной терапии)", "Учебный корпус №6", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4406", "6", "Учебный корпус №6", "", "4406"},
        {"1-4 (кафедра госпитальной терапии)", "Учебный корпус №6", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4414", "6", "Учебный корпус №6", "", "4414"},
        {"3-16 (кафедра госпитальной терапии)", "Учебный корпус №6", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5101", "6", "Учебный корпус №6", "", "5101"},
        {"2-13 актовый зал", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5285", "7", "Учебный корпус №7", "", "5285"},
        {"2-13 в", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9797", "7", "Учебный корпус №7", "", "9797"},
        {"101", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4706", "7", "Учебный корпус №7", "", "4706"},
        {"103 (106)", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4746", "7", "Учебный корпус №7", "", "4746"},
        {"104", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4948", "7", "Учебный корпус №7", "", "4948"},
        {"105", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4933", "7", "Учебный корпус №7", "", "4933"},
        {"106", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4239", "7", "Учебный корпус №7", "", "4239"},
        {"109 тренажерный зал", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4382", "7", "Учебный корпус №7", "", "4382"},
        {"209", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5297", "7", "Учебный корпус №7", "", "5297"},
        {"211", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5304", "7", "Учебный корпус №7", "", "5304"},
        {"211 а", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5310", "7", "Учебный корпус №7", "", "5310"},
        {"211 а", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9736", "7", "Учебный корпус №7", "", "9736"},
        {"213а", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5509", "7", "Учебный корпус №7", "", "5509"},
        {"213б", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5335", "7", "Учебный корпус №7", "", "5335"},
        {"214", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9342", "7", "Учебный корпус №7", "", "9342"},
        {"215", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5356", "7", "Учебный корпус №7", "", "5356"},
        {"216", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5464", "7", "Учебный корпус №7", "", "5464"},
        {"217", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5459", "7", "Учебный корпус №7", "", "5459"},
        {"218", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5452", "7", "Учебный корпус №7", "", "5452"},
        {"219", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9738", "7", "Учебный корпус №7", "", "9738"},
        {"219 а", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9739", "7", "Учебный корпус №7", "", "9739"},
        {"220", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5407", "7", "Учебный корпус №7", "", "5407"},
        {"301", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5655", "7", "Учебный корпус №7", "", "5655"},
        {"302", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5595", "7", "Учебный корпус №7", "", "5595"},
        {"303", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5629", "7", "Учебный корпус №7", "", "5629"},
        {"304", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5618", "7", "Учебный корпус №7", "", "5618"},
        {"304а", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9572", "7", "Учебный корпус №7", "", "9572"},
        {"305", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5607", "7", "Учебный корпус №7", "", "5607"},
        {"305 а", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9343", "7", "Учебный корпус №7", "", "9343"},
        {"306", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5948", "7", "Учебный корпус №7", "", "5948"},
        {"306", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9741", "7", "Учебный корпус №7", "", "9741"},
        {"306 а", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9740", "7", "Учебный корпус №7", "", "9740"},
        {"307", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5663", "7", "Учебный корпус №7", "", "5663"},
        {"308", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5695", "7", "Учебный корпус №7", "", "5695"},
        {"310", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5823", "7", "Учебный корпус №7", "", "5823"},
        {"311", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5832", "7", "Учебный корпус №7", "", "5832"},
        {"312", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5859", "7", "Учебный корпус №7", "", "5859"},
        {"313", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5856", "7", "Учебный корпус №7", "", "5856"},
        {"314", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5946", "7", "Учебный корпус №7", "", "5946"},
        {"315", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5868", "7", "Учебный корпус №7", "", "5868"},
        {"316", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5879", "7", "Учебный корпус №7", "", "5879"},
        {"317", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5885", "7", "Учебный корпус №7", "", "5885"},
        {"318", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5943", "7", "Учебный корпус №7", "", "5943"},
        {"319", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5893", "7", "Учебный корпус №7", "", "5893"},
        {"320", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5899", "7", "Учебный корпус №7", "", "5899"},
        {"322", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5905", "7", "Учебный корпус №7", "", "5905"},
        {"323", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5923", "7", "Учебный корпус №7", "", "5923"},
        {"324", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5909", "7", "Учебный корпус №7", "", "5909"},
        {"401", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5988", "7", "Учебный корпус №7", "", "5988"},
        {"403", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5977", "7", "Учебный корпус №7", "", "5977"},
        {"404", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5959", "7", "Учебный корпус №7", "", "5959"},
        {"405", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5970", "7", "Учебный корпус №7", "", "5970"},
        {"406", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5965", "7", "Учебный корпус №7", "", "5965"},
        {"406 а", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9701", "7", "Учебный корпус №7", "", "9701"},
        {"407", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6112", "7", "Учебный корпус №7", "", "6112"},
        {"410", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5998", "7", "Учебный корпус №7", "", "5998"},
        {"411", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9743", "7", "Учебный корпус №7", "", "9743"},
        {"411", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9744", "7", "Учебный корпус №7", "", "9744"},
        {"411 а", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9742", "7", "Учебный корпус №7", "", "9742"},
        {"412", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6014", "7", "Учебный корпус №7", "", "6014"},
        {"413", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6106", "7", "Учебный корпус №7", "", "6106"},
        {"413 а", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9745", "7", "Учебный корпус №7", "", "9745"},
        {"414", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6022", "7", "Учебный корпус №7", "", "6022"},
        {"415", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6027", "7", "Учебный корпус №7", "", "6027"},
        {"416", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6035", "7", "Учебный корпус №7", "", "6035"},
        {"417", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6081", "7", "Учебный корпус №7", "", "6081"},
        {"418", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6038", "7", "Учебный корпус №7", "", "6038"},
        {"420", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6048", "7", "Учебный корпус №7", "", "6048"},
        {"421", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6065", "7", "Учебный корпус №7", "", "6065"},
        {"422", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6051", "7", "Учебный корпус №7", "", "6051"},
        {"501", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6199", "7", "Учебный корпус №7", "", "6199"},
        {"503", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6145", "7", "Учебный корпус №7", "", "6145"},
        {"504", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6190", "7", "Учебный корпус №7", "", "6190"},
        {"505", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6153", "7", "Учебный корпус №7", "", "6153"},
        {"506", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6179", "7", "Учебный корпус №7", "", "6179"},
        {"507", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6171", "7", "Учебный корпус №7", "", "6171"},
        {"508", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6232", "7", "Учебный корпус №7", "", "6232"},
        {"509", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6218", "7", "Учебный корпус №7", "", "6218"},
        {"509 а", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9747", "7", "Учебный корпус №7", "", "9747"},
        {"510", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6243", "7", "Учебный корпус №7", "", "6243"},
        {"512", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6252", "7", "Учебный корпус №7", "", "6252"},
        {"512 а", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9753", "7", "Учебный корпус №7", "", "9753"},
        {"513", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6262", "7", "Учебный корпус №7", "", "6262"},
        {"514", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6366", "7", "Учебный корпус №7", "", "6366"},
        {"515", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6272", "7", "Учебный корпус №7", "", "6272"},
        {"516", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6355", "7", "Учебный корпус №7", "", "6355"},
        {"516а", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9586", "7", "Учебный корпус №7", "", "9586"},
        {"517", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6277", "7", "Учебный корпус №7", "", "6277"},
        {"518", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6350", "7", "Учебный корпус №7", "", "6350"},
        {"519", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9752", "7", "Учебный корпус №7", "", "9752"},
        {"520", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6297", "7", "Учебный корпус №7", "", "6297"},
        {"521", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6303", "7", "Учебный корпус №7", "", "6303"},
        {"522", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6311", "7", "Учебный корпус №7", "", "6311"},
        {"523", "Учебный корпус №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6319", "7", "Учебный корпус №7", "", "6319"},
        {"Учебный кабинет № 1", "Общежитие № 8 • Здание учебных мастерских (Преображенская, 38 б)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=10000", "8", "Общежитие № 8", "Здание учебных мастерских (Преображенская, 38 б)", "10000"},
        {"Учебный кабинет № 2", "Общежитие № 8 • Здание учебных мастерских (Преображенская, 38 б)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9999", "8", "Общежитие № 8", "Здание учебных мастерских (Преображенская, 38 б)", "9999"},
        {"2 спортивный зал", "Учебный корпус №8 • Здание учебных мастерских (Преображенская, 38 б)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4171", "8", "Учебный корпус №8", "Здание учебных мастерских (Преображенская, 38 б)", "4171"},
        {"2 тренажерный зал", "Учебный корпус №8 • Здание учебных мастерских (Преображенская, 38 б)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4140", "8", "Учебный корпус №8", "Здание учебных мастерских (Преображенская, 38 б)", "4140"},
        {"6", "Учебный корпус №8 • Здание учебных мастерских (Преображенская, 38 б)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4165", "8", "Учебный корпус №8", "Здание учебных мастерских (Преображенская, 38 б)", "4165"},
        {"11", "Учебный корпус №8 • Здание учебных мастерских (Преображенская, 38 б)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4152", "8", "Учебный корпус №8", "Здание учебных мастерских (Преображенская, 38 б)", "4152"},
        {"1-1", "Учебный корпус №9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4312", "9", "Учебный корпус №9", "", "4312"},
        {"1-2", "Учебный корпус №9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4319", "9", "Учебный корпус №9", "", "4319"},
        {"1-4", "Учебный корпус №9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9722", "9", "Учебный корпус №9", "", "9722"},
        {"1-5", "Учебный корпус №9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4376", "9", "Учебный корпус №9", "", "4376"},
        {"1-10", "Учебный корпус №9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4464", "9", "Учебный корпус №9", "", "4464"},
        {"1-12", "Учебный корпус №9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4430", "9", "Учебный корпус №9", "", "4430"},
        {"1-13", "Учебный корпус №9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4419", "9", "Учебный корпус №9", "", "4419"},
        {"1-15", "Учебный корпус №9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4403", "9", "Учебный корпус №9", "", "4403"},
        {"1-16", "Учебный корпус №9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4393", "9", "Учебный корпус №9", "", "4393"},
        {"1-17", "Учебный корпус №9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9717", "9", "Учебный корпус №9", "", "9717"},
        {"1-23", "Учебный корпус №9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4224", "9", "Учебный корпус №9", "", "4224"},
        {"2-3", "Учебный корпус №9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4624", "9", "Учебный корпус №9", "", "4624"},
        {"2-4", "Учебный корпус №9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4854", "9", "Учебный корпус №9", "", "4854"},
        {"2-6", "Учебный корпус №9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4684", "9", "Учебный корпус №9", "", "4684"},
        {"2-8", "Учебный корпус №9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4784", "9", "Учебный корпус №9", "", "4784"},
        {"2-9", "Учебный корпус №9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4774", "9", "Учебный корпус №9", "", "4774"},
        {"2-10", "Учебный корпус №9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4763", "9", "Учебный корпус №9", "", "4763"},
        {"2-11", "Учебный корпус №9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4748", "9", "Учебный корпус №9", "", "4748"},
        {"2-12", "Учебный корпус №9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4719", "9", "Учебный корпус №9", "", "4719"},
        {"2-13", "Учебный корпус №9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4709", "9", "Учебный корпус №9", "", "4709"},
        {"2-14", "Учебный корпус №9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4695", "9", "Учебный корпус №9", "", "4695"},
        {"3-8", "Учебный корпус №9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5046", "9", "Учебный корпус №9", "", "5046"},
        {"3-13", "Учебный корпус №9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5164", "9", "Учебный корпус №9", "", "5164"},
        {"3-14", "Учебный корпус №9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5140", "9", "Учебный корпус №9", "", "5140"},
        {"3-15", "Учебный корпус №9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5131", "9", "Учебный корпус №9", "", "5131"},
        {"1-10", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7159", "10", "Учебный корпус №10", "", "7159"},
        {"1-10", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7162", "10", "Учебный корпус №10", "", "7162"},
        {"1-12", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7165", "10", "Учебный корпус №10", "", "7165"},
        {"1-13", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7267", "10", "Учебный корпус №10", "", "7267"},
        {"1-14 а", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7090", "10", "Учебный корпус №10", "", "7090"},
        {"1-15", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7264", "10", "Учебный корпус №10", "", "7264"},
        {"1-16", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7176", "10", "Учебный корпус №10", "", "7176"},
        {"1-18", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7180", "10", "Учебный корпус №10", "", "7180"},
        {"1-19", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7262", "10", "Учебный корпус №10", "", "7262"},
        {"2-1", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8032", "10", "Учебный корпус №10", "", "8032"},
        {"2-1а", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7562", "10", "Учебный корпус №10", "", "7562"},
        {"2-3", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8014", "10", "Учебный корпус №10", "", "8014"},
        {"2-7", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7968", "10", "Учебный корпус №10", "", "7968"},
        {"2-9", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7963", "10", "Учебный корпус №10", "", "7963"},
        {"2-11", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7956", "10", "Учебный корпус №10", "", "7956"},
        {"2-12", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7590", "10", "Учебный корпус №10", "", "7590"},
        {"2-20", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7608", "10", "Учебный корпус №10", "", "7608"},
        {"2-25", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7832", "10", "Учебный корпус №10", "", "7832"},
        {"2-27", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7821", "10", "Учебный корпус №10", "", "7821"},
        {"3-1", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8253", "10", "Учебный корпус №10", "", "8253"},
        {"3-3", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8251", "10", "Учебный корпус №10", "", "8251"},
        {"3-5", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8249", "10", "Учебный корпус №10", "", "8249"},
        {"3-7", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8248", "10", "Учебный корпус №10", "", "8248"},
        {"3-9", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8244", "10", "Учебный корпус №10", "", "8244"},
        {"3-11", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8241", "10", "Учебный корпус №10", "", "8241"},
        {"3-13", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8236", "10", "Учебный корпус №10", "", "8236"},
        {"3-15", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8231", "10", "Учебный корпус №10", "", "8231"},
        {"3-17", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8223", "10", "Учебный корпус №10", "", "8223"},
        {"3-19", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8218", "10", "Учебный корпус №10", "", "8218"},
        {"3-20", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8207", "10", "Учебный корпус №10", "", "8207"},
        {"3-21", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8214", "10", "Учебный корпус №10", "", "8214"},
        {"3-22", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8213", "10", "Учебный корпус №10", "", "8213"},
        {"3-23", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8212", "10", "Учебный корпус №10", "", "8212"},
        {"3-2,3-4", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8124", "10", "Учебный корпус №10", "", "8124"},
        {"3-25", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8210", "10", "Учебный корпус №10", "", "8210"},
        {"3-34", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8250", "10", "Учебный корпус №10", "", "8250"},
        {"4-01", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7758", "10", "Учебный корпус №10", "", "7758"},
        {"4-1", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8010", "10", "Учебный корпус №10", "", "8010"},
        {"4-2", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7761", "10", "Учебный корпус №10", "", "7761"},
        {"4-3", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8003", "10", "Учебный корпус №10", "", "8003"},
        {"4-5", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8001", "10", "Учебный корпус №10", "", "8001"},
        {"4-7", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7997", "10", "Учебный корпус №10", "", "7997"},
        {"4-8б", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7786", "10", "Учебный корпус №10", "", "7786"},
        {"4-9", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7992", "10", "Учебный корпус №10", "", "7992"},
        {"4-11", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7986", "10", "Учебный корпус №10", "", "7986"},
        {"4-13", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7974", "10", "Учебный корпус №10", "", "7974"},
        {"4-15", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7969", "10", "Учебный корпус №10", "", "7969"},
        {"4-17", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7964", "10", "Учебный корпус №10", "", "7964"},
        {"4-18", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7837", "10", "Учебный корпус №10", "", "7837"},
        {"4-19", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7958", "10", "Учебный корпус №10", "", "7958"},
        {"4-20", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7843", "10", "Учебный корпус №10", "", "7843"},
        {"4-21", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7954", "10", "Учебный корпус №10", "", "7954"},
        {"4-23", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7946", "10", "Учебный корпус №10", "", "7946"},
        {"4-27", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7980", "10", "Учебный корпус №10", "", "7980"},
        {"4-30", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7871", "10", "Учебный корпус №10", "", "7871"},
        {"4-31", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7875", "10", "Учебный корпус №10", "", "7875"},
        {"4-32", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7879", "10", "Учебный корпус №10", "", "7879"},
        {"4-33", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7885", "10", "Учебный корпус №10", "", "7885"},
        {"5-5", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8116", "10", "Учебный корпус №10", "", "8116"},
        {"5-7", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8123", "10", "Учебный корпус №10", "", "8123"},
        {"5-8", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8128", "10", "Учебный корпус №10", "", "8128"},
        {"5-9", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8138", "10", "Учебный корпус №10", "", "8138"},
        {"5-10", "Учебный корпус №10", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8147", "10", "Учебный корпус №10", "", "8147"},
        {"1-2", "Учебный корпус №11", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5339", "11", "Учебный корпус №11", "", "5339"},
        {"1-3", "Учебный корпус №11", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5340", "11", "Учебный корпус №11", "", "5340"},
        {"1", "Учебный корпус №11", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6754", "11", "Учебный корпус №11", "", "6754"},
        {"2", "Учебный корпус №11", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9725", "11", "Учебный корпус №11", "", "9725"},
        {"3-1 ИФХиБ", "Учебный корпус №11", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6777", "11", "Учебный корпус №11", "", "6777"},
        {"3-1 проектория", "Учебный корпус №11", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9757", "11", "Учебный корпус №11", "", "9757"},
        {"3-2( Проектория)", "Учебный корпус №11", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9762", "11", "Учебный корпус №11", "", "9762"},
        {"3-2(тех. продуктов питания)", "Учебный корпус №11", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6663", "11", "Учебный корпус №11", "", "6663"},
        {"3-3", "Учебный корпус №11", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6804", "11", "Учебный корпус №11", "", "6804"},
        {"3-3(тех. продуктов питания)", "Учебный корпус №11", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6810", "11", "Учебный корпус №11", "", "6810"},
        {"3-4 (Проектория)", "Учебный корпус №11", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9755", "11", "Учебный корпус №11", "", "9755"},
        {"3-5 (Проектория)", "Учебный корпус №11", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9756", "11", "Учебный корпус №11", "", "9756"},
        {"3-6 (Проектория)", "Учебный корпус №11", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9763", "11", "Учебный корпус №11", "", "9763"},
        {"3-7(Проектория-сцена)", "Учебный корпус №11", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9758", "11", "Учебный корпус №11", "", "9758"},
        {"3-8 (Проектория)", "Учебный корпус №11", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9759", "11", "Учебный корпус №11", "", "9759"},
        {"3-9(Проектория)", "Учебный корпус №11", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9760", "11", "Учебный корпус №11", "", "9760"},
        {"3", "Учебный корпус №11", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9726", "11", "Учебный корпус №11", "", "9726"},
        {"5", "Учебный корпус №11", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9730", "11", "Учебный корпус №11", "", "9730"},
        {"7", "Учебный корпус №11", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9731", "11", "Учебный корпус №11", "", "9731"},
        {"8", "Учебный корпус №11", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9728", "11", "Учебный корпус №11", "", "9728"},
        {"201", "Учебный корпус №11", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9328", "11", "Учебный корпус №11", "", "9328"},
        {"205", "Учебный корпус №11", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9333", "11", "Учебный корпус №11", "", "9333"},
        {"212", "Учебный корпус №11", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9329", "11", "Учебный корпус №11", "", "9329"},
        {"213", "Учебный корпус №11", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9330", "11", "Учебный корпус №11", "", "9330"},
        {"214", "Учебный корпус №11", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9331", "11", "Учебный корпус №11", "", "9331"},
        {"302", "Учебный корпус №11", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9628", "11", "Учебный корпус №11", "", "9628"},
        {"2-26 музей", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6156", "12", "Учебный корпус №12", "", "6156"},
        {"3-26", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6760", "12", "Учебный корпус №12", "", "6760"},
        {"5-3", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7091", "12", "Учебный корпус №12", "", "7091"},
        {"5-6", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7073", "12", "Учебный корпус №12", "", "7073"},
        {"5-7", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7103", "12", "Учебный корпус №12", "", "7103"},
        {"5-8", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7067", "12", "Учебный корпус №12", "", "7067"},
        {"5-12", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7061", "12", "Учебный корпус №12", "", "7061"},
        {"5-13", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7117", "12", "Учебный корпус №12", "", "7117"},
        {"5-14", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7054", "12", "Учебный корпус №12", "", "7054"},
        {"6-7", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7241", "12", "Учебный корпус №12", "", "7241"},
        {"6-11", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8435", "12", "Учебный корпус №12", "", "8435"},
        {"6-13", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8436", "12", "Учебный корпус №12", "", "8436"},
        {"6-15", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8437", "12", "Учебный корпус №12", "", "8437"},
        {"6-16", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7354", "12", "Учебный корпус №12", "", "7354"},
        {"6-6, 6-8", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7372", "12", "Учебный корпус №12", "", "7372"},
        {"6-10, 6-12", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7363", "12", "Учебный корпус №12", "", "7363"},
        {"7-3", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7589", "12", "Учебный корпус №12", "", "7589"},
        {"7-4", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7730", "12", "Учебный корпус №12", "", "7730"},
        {"7-5", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7591", "12", "Учебный корпус №12", "", "7591"},
        {"7-6", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7729", "12", "Учебный корпус №12", "", "7729"},
        {"7-8", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7725", "12", "Учебный корпус №12", "", "7725"},
        {"7-9", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7599", "12", "Учебный корпус №12", "", "7599"},
        {"7-10", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7724", "12", "Учебный корпус №12", "", "7724"},
        {"7-12", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9945", "12", "Учебный корпус №12", "", "9945"},
        {"7-14", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7722", "12", "Учебный корпус №12", "", "7722"},
        {"7-15", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7634", "12", "Учебный корпус №12", "", "7634"},
        {"7-16", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7720", "12", "Учебный корпус №12", "", "7720"},
        {"7-17", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7636", "12", "Учебный корпус №12", "", "7636"},
        {"8-4", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7889", "12", "Учебный корпус №12", "", "7889"},
        {"8-5", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7751", "12", "Учебный корпус №12", "", "7751"},
        {"8-8", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7819", "12", "Учебный корпус №12", "", "7819"},
        {"8-9", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7757", "12", "Учебный корпус №12", "", "7757"},
        {"8-10", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7816", "12", "Учебный корпус №12", "", "7816"},
        {"8-12", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7814", "12", "Учебный корпус №12", "", "7814"},
        {"8-14", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7874", "12", "Учебный корпус №12", "", "7874"},
        {"8-17", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7763", "12", "Учебный корпус №12", "", "7763"},
        {"9-3", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7929", "12", "Учебный корпус №12", "", "7929"},
        {"9-6", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8048", "12", "Учебный корпус №12", "", "8048"},
        {"9-8", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8047", "12", "Учебный корпус №12", "", "8047"},
        {"9-12", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8046", "12", "Учебный корпус №12", "", "8046"},
        {"9-28", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8050", "12", "Учебный корпус №12", "", "8050"},
        {"9-41", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8051", "12", "Учебный корпус №12", "", "8051"},
        {"12-1", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7962", "12", "Учебный корпус №12", "", "7962"},
        {"12-2", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7971", "12", "Учебный корпус №12", "", "7971"},
        {"12-3", "Учебный корпус №12", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7976", "12", "Учебный корпус №12", "", "7976"},
        {"1-5", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4698", "13", "Учебный корпус №13", "", "4698"},
        {"1-6", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4934", "13", "Учебный корпус №13", "", "4934"},
        {"1-10", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4919", "13", "Учебный корпус №13", "", "4919"},
        {"1-11", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4764", "13", "Учебный корпус №13", "", "4764"},
        {"1-13", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4783", "13", "Учебный корпус №13", "", "4783"},
        {"1-14", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4916", "13", "Учебный корпус №13", "", "4916"},
        {"1-15", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4801", "13", "Учебный корпус №13", "", "4801"},
        {"1-17", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4812", "13", "Учебный корпус №13", "", "4812"},
        {"1-19", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4821", "13", "Учебный корпус №13", "", "4821"},
        {"1-28", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4831", "13", "Учебный корпус №13", "", "4831"},
        {"2-5", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4996", "13", "Учебный корпус №13", "", "4996"},
        {"2-11", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5016", "13", "Учебный корпус №13", "", "5016"},
        {"2-13", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5020", "13", "Учебный корпус №13", "", "5020"},
        {"2-14", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5102", "13", "Учебный корпус №13", "", "5102"},
        {"2-14", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5107", "13", "Учебный корпус №13", "", "5107"},
        {"2-17", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5030", "13", "Учебный корпус №13", "", "5030"},
        {"2-18", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5092", "13", "Учебный корпус №13", "", "5092"},
        {"2-19", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5035", "13", "Учебный корпус №13", "", "5035"},
        {"2-21", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5039", "13", "Учебный корпус №13", "", "5039"},
        {"2-22", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5079", "13", "Учебный корпус №13", "", "5079"},
        {"2-24", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5073", "13", "Учебный корпус №13", "", "5073"},
        {"2-26", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5069", "13", "Учебный корпус №13", "", "5069"},
        {"3-7", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5210", "13", "Учебный корпус №13", "", "5210"},
        {"3-8", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5473", "13", "Учебный корпус №13", "", "5473"},
        {"3-17", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5241", "13", "Учебный корпус №13", "", "5241"},
        {"3-19", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5244", "13", "Учебный корпус №13", "", "5244"},
        {"3-21", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5251", "13", "Учебный корпус №13", "", "5251"},
        {"3-23", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5254", "13", "Учебный корпус №13", "", "5254"},
        {"3-34", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5262", "13", "Учебный корпус №13", "", "5262"},
        {"4-5", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5597", "13", "Учебный корпус №13", "", "5597"},
        {"4-7", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5611", "13", "Учебный корпус №13", "", "5611"},
        {"4-9", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5638", "13", "Учебный корпус №13", "", "5638"},
        {"4-11", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5659", "13", "Учебный корпус №13", "", "5659"},
        {"4-13", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5669", "13", "Учебный корпус №13", "", "5669"},
        {"4-14", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5750", "13", "Учебный корпус №13", "", "5750"},
        {"4-15", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5679", "13", "Учебный корпус №13", "", "5679"},
        {"4-16", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5743", "13", "Учебный корпус №13", "", "5743"},
        {"4-18", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5733", "13", "Учебный корпус №13", "", "5733"},
        {"4-20", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5720", "13", "Учебный корпус №13", "", "5720"},
        {"4-26", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5699", "13", "Учебный корпус №13", "", "5699"},
        {"6-5", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6279", "13", "Учебный корпус №13", "", "6279"},
        {"6-6", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6636", "13", "Учебный корпус №13", "", "6636"},
        {"6-7", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6290", "13", "Учебный корпус №13", "", "6290"},
        {"6-9", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6300", "13", "Учебный корпус №13", "", "6300"},
        {"6-10", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6618", "13", "Учебный корпус №13", "", "6618"},
        {"6-13", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6363", "13", "Учебный корпус №13", "", "6363"},
        {"6-15", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6376", "13", "Учебный корпус №13", "", "6376"},
        {"6-17", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6399", "13", "Учебный корпус №13", "", "6399"},
        {"6-19", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6405", "13", "Учебный корпус №13", "", "6405"},
        {"6-22", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6547", "13", "Учебный корпус №13", "", "6547"},
        {"6-23", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6439", "13", "Учебный корпус №13", "", "6439"},
        {"6-24", "Учебный корпус №13", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6537", "13", "Учебный корпус №13", "", "6537"},
        {"1-5", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4266", "14", "Учебный корпус №14", "", "4266"},
        {"1-9", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4281", "14", "Учебный корпус №14", "", "4281"},
        {"2-1", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4703", "14", "Учебный корпус №14", "", "4703"},
        {"2-2", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4631", "14", "Учебный корпус №14", "", "4631"},
        {"2-7", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4744", "14", "Учебный корпус №14", "", "4744"},
        {"2-10", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4844", "14", "Учебный корпус №14", "", "4844"},
        {"2-12", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4836", "14", "Учебный корпус №14", "", "4836"},
        {"2-14", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4830", "14", "Учебный корпус №14", "", "4830"},
        {"2-18", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4815", "14", "Учебный корпус №14", "", "4815"},
        {"3-5", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6030", "14", "Учебный корпус №14", "", "6030"},
        {"3-7", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6045", "14", "Учебный корпус №14", "", "6045"},
        {"3-9", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6066", "14", "Учебный корпус №14", "", "6066"},
        {"3-10", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6665", "14", "Учебный корпус №14", "", "6665"},
        {"3-11", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6088", "14", "Учебный корпус №14", "", "6088"},
        {"3-13", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6120", "14", "Учебный корпус №14", "", "6120"},
        {"3-16", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6637", "14", "Учебный корпус №14", "", "6637"},
        {"3-20", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6609", "14", "Учебный корпус №14", "", "6609"},
        {"3-22", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6592", "14", "Учебный корпус №14", "", "6592"},
        {"4-1", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7253", "14", "Учебный корпус №14", "", "7253"},
        {"4-2", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6902", "14", "Учебный корпус №14", "", "6902"},
        {"4-3", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7277", "14", "Учебный корпус №14", "", "7277"},
        {"4-7", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7299", "14", "Учебный корпус №14", "", "7299"},
        {"4-9", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7303", "14", "Учебный корпус №14", "", "7303"},
        {"4-10", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7355", "14", "Учебный корпус №14", "", "7355"},
        {"4-11", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7306", "14", "Учебный корпус №14", "", "7306"},
        {"6-1", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7537", "14", "Учебный корпус №14", "", "7537"},
        {"6-3", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7549", "14", "Учебный корпус №14", "", "7549"},
        {"6-5", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7580", "14", "Учебный корпус №14", "", "7580"},
        {"6-7", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7588", "14", "Учебный корпус №14", "", "7588"},
        {"6-9", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7617", "14", "Учебный корпус №14", "", "7617"},
        {"6-10", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7867", "14", "Учебный корпус №14", "", "7867"},
        {"6-11", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7691", "14", "Учебный корпус №14", "", "7691"},
        {"6-13", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7650", "14", "Учебный корпус №14", "", "7650"},
        {"6-15", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7705", "14", "Учебный корпус №14", "", "7705"},
        {"6-17", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7706", "14", "Учебный корпус №14", "", "7706"},
        {"6-19", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7710", "14", "Учебный корпус №14", "", "7710"},
        {"6-32", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7766", "14", "Учебный корпус №14", "", "7766"},
        {"6-34", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7779", "14", "Учебный корпус №14", "", "7779"},
        {"101", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4491", "14", "Учебный корпус №14", "", "4491"},
        {"102", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4503", "14", "Учебный корпус №14", "", "4503"},
        {"103а", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4559", "14", "Учебный корпус №14", "", "4559"},
        {"104", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4573", "14", "Учебный корпус №14", "", "4573"},
        {"105", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4428", "14", "Учебный корпус №14", "", "4428"},
        {"108", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4457", "14", "Учебный корпус №14", "", "4457"},
        {"109", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4465", "14", "Учебный корпус №14", "", "4465"},
        {"305", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6500", "14", "Учебный корпус №14", "", "6500"},
        {"305а", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6558", "14", "Учебный корпус №14", "", "6558"},
        {"306", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6569", "14", "Учебный корпус №14", "", "6569"},
        {"307", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6159", "14", "Учебный корпус №14", "", "6159"},
        {"308", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6169", "14", "Учебный корпус №14", "", "6169"},
        {"309", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6231", "14", "Учебный корпус №14", "", "6231"},
        {"401", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7382", "14", "Учебный корпус №14", "", "7382"},
        {"402", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7384", "14", "Учебный корпус №14", "", "7384"},
        {"404", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7415", "14", "Учебный корпус №14", "", "7415"},
        {"405", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7357", "14", "Учебный корпус №14", "", "7357"},
        {"406", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7360", "14", "Учебный корпус №14", "", "7360"},
        {"407", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7362", "14", "Учебный корпус №14", "", "7362"},
        {"408", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7371", "14", "Учебный корпус №14", "", "7371"},
        {"409", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7365", "14", "Учебный корпус №14", "", "7365"},
        {"410", "Учебный корпус №14", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7373", "14", "Учебный корпус №14", "", "7373"},
        {"1-12", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8484", "15", "Учебный корпус №15", "", "8484"},
        {"1-32", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5255", "15", "Учебный корпус №15", "", "5255"},
        {"1-33", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9970", "15", "Учебный корпус №15", "", "9970"},
        {"2-20 (1)", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5334", "15", "Учебный корпус №15", "", "5334"},
        {"2-20 (2)", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9009", "15", "Учебный корпус №15", "", "9009"},
        {"2-22", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5614", "15", "Учебный корпус №15", "", "5614"},
        {"2-5, 2-8", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5465", "15", "Учебный корпус №15", "", "5465"},
        {"3-1-1", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5745", "15", "Учебный корпус №15", "", "5745"},
        {"3-1-2", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8864", "15", "Учебный корпус №15", "", "8864"},
        {"3-1-3", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8866", "15", "Учебный корпус №15", "", "8866"},
        {"3-1-4", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8867", "15", "Учебный корпус №15", "", "8867"},
        {"3-8", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5812", "15", "Учебный корпус №15", "", "5812"},
        {"3-9", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5827", "15", "Учебный корпус №15", "", "5827"},
        {"3-10 (Музей)", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6215", "15", "Учебный корпус №15", "", "6215"},
        {"3-13", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5843", "15", "Учебный корпус №15", "", "5843"},
        {"3-14б", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6253", "15", "Учебный корпус №15", "", "6253"},
        {"3-15", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5849", "15", "Учебный корпус №15", "", "5849"},
        {"3-16", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5887", "15", "Учебный корпус №15", "", "5887"},
        {"3-20", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6026", "15", "Учебный корпус №15", "", "6026"},
        {"3-22", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6032", "15", "Учебный корпус №15", "", "6032"},
        {"3-25", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6039", "15", "Учебный корпус №15", "", "6039"},
        {"4-7-1", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6372", "15", "Учебный корпус №15", "", "6372"},
        {"4-7-2", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6364", "15", "Учебный корпус №15", "", "6364"},
        {"4-12", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6748", "15", "Учебный корпус №15", "", "6748"},
        {"4-12а", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6727", "15", "Учебный корпус №15", "", "6727"},
        {"4-14", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6672", "15", "Учебный корпус №15", "", "6672"},
        {"4-17", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6654", "15", "Учебный корпус №15", "", "6654"},
        {"4-18а", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6769", "15", "Учебный корпус №15", "", "6769"},
        {"4-18б", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6756", "15", "Учебный корпус №15", "", "6756"},
        {"5-0-1", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9698", "15", "Учебный корпус №15", "", "9698"},
        {"5-0-2", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9699", "15", "Учебный корпус №15", "", "9699"},
        {"5-0-3", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9700", "15", "Учебный корпус №15", "", "9700"},
        {"5-2", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6803", "15", "Учебный корпус №15", "", "6803"},
        {"5-9", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6817", "15", "Учебный корпус №15", "", "6817"},
        {"5-13", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6831", "15", "Учебный корпус №15", "", "6831"},
        {"5-15", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7021", "15", "Учебный корпус №15", "", "7021"},
        {"5-16б", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6937", "15", "Учебный корпус №15", "", "6937"},
        {"5-17", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7039", "15", "Учебный корпус №15", "", "7039"},
        {"5-18-1", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7047", "15", "Учебный корпус №15", "", "7047"},
        {"5-18-2", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7041", "15", "Учебный корпус №15", "", "7041"},
        {"5-19", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7044", "15", "Учебный корпус №15", "", "7044"},
        {"5-23", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7051", "15", "Учебный корпус №15", "", "7051"},
        {"5-25", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7080", "15", "Учебный корпус №15", "", "7080"},
        {"5-28", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7074", "15", "Учебный корпус №15", "", "7074"},
        {"5-30", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7108", "15", "Учебный корпус №15", "", "7108"},
        {"5-30 а", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7113", "15", "Учебный корпус №15", "", "7113"},
        {"5-31", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7116", "15", "Учебный корпус №15", "", "7116"},
        {"5-32-1", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6805", "15", "Учебный корпус №15", "", "6805"},
        {"5-32-2", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6808", "15", "Учебный корпус №15", "", "6808"},
        {"6-2 (1)", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7158", "15", "Учебный корпус №15", "", "7158"},
        {"6-2 (2)", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7161", "15", "Учебный корпус №15", "", "7161"},
        {"6-11", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7243", "15", "Учебный корпус №15", "", "7243"},
        {"6-12-2", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9606", "15", "Учебный корпус №15", "", "9606"},
        {"6-14", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7231", "15", "Учебный корпус №15", "", "7231"},
        {"6-14-2", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9605", "15", "Учебный корпус №15", "", "9605"},
        {"6-18-1", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7252", "15", "Учебный корпус №15", "", "7252"},
        {"6-18-2", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7250", "15", "Учебный корпус №15", "", "7250"},
        {"6-18-3 (6-18а)", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7257", "15", "Учебный корпус №15", "", "7257"},
        {"6-18-4 (6-18б)", "Учебный корпус №15", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7260", "15", "Учебный корпус №15", "", "7260"},
        {"Зал МКЦ", "Учебный корпус №16", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5815", "16", "Учебный корпус №16", "", "5815"},
        {"0-2", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9025", "17", "Учебный корпус №17", "", "9025"},
        {"0-3", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4528", "17", "Учебный корпус №17", "", "4528"},
        {"0-22", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5485", "17", "Учебный корпус №17", "", "5485"},
        {"0-24", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5365", "17", "Учебный корпус №17", "", "5365"},
        {"0-37", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=4361", "17", "Учебный корпус №17", "", "4361"},
        {"1-6", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5570", "17", "Учебный корпус №17", "", "5570"},
        {"1-11", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5719", "17", "Учебный корпус №17", "", "5719"},
        {"1-12", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5734", "17", "Учебный корпус №17", "", "5734"},
        {"1-12", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9889", "17", "Учебный корпус №17", "", "9889"},
        {"1-14", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5987", "17", "Учебный корпус №17", "", "5987"},
        {"1-14 (1-3)", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5656", "17", "Учебный корпус №17", "", "5656"},
        {"1-17", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5864", "17", "Учебный корпус №17", "", "5864"},
        {"1-17", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5873", "17", "Учебный корпус №17", "", "5873"},
        {"1-17а", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5871", "17", "Учебный корпус №17", "", "5871"},
        {"1-2,1-4", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=5646", "17", "Учебный корпус №17", "", "5646"},
        {"2-1", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6202", "17", "Учебный корпус №17", "", "6202"},
        {"2-2", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6210", "17", "Учебный корпус №17", "", "6210"},
        {"2-3", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6217", "17", "Учебный корпус №17", "", "6217"},
        {"2-6", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6238", "17", "Учебный корпус №17", "", "6238"},
        {"2-8", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6259", "17", "Учебный корпус №17", "", "6259"},
        {"2-9", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6281", "17", "Учебный корпус №17", "", "6281"},
        {"2-10", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6289", "17", "Учебный корпус №17", "", "6289"},
        {"2-12", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6305", "17", "Учебный корпус №17", "", "6305"},
        {"2-15", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6343", "17", "Учебный корпус №17", "", "6343"},
        {"2-28", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6415", "17", "Учебный корпус №17", "", "6415"},
        {"2-29", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6056", "17", "Учебный корпус №17", "", "6056"},
        {"2-17, 2-19", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6365", "17", "Учебный корпус №17", "", "6365"},
        {"2-26, 2-28", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6411", "17", "Учебный корпус №17", "", "6411"},
        {"3-2", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6586", "17", "Учебный корпус №17", "", "6586"},
        {"3-4", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6601", "17", "Учебный корпус №17", "", "6601"},
        {"3-5", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6608", "17", "Учебный корпус №17", "", "6608"},
        {"3-6", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6615", "17", "Учебный корпус №17", "", "6615"},
        {"3-7", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6624", "17", "Учебный корпус №17", "", "6624"},
        {"3-9", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6674", "17", "Учебный корпус №17", "", "6674"},
        {"3-13", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6700", "17", "Учебный корпус №17", "", "6700"},
        {"3-26", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6779", "17", "Учебный корпус №17", "", "6779"},
        {"3-28", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6495", "17", "Учебный корпус №17", "", "6495"},
        {"3-29", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6501", "17", "Учебный корпус №17", "", "6501"},
        {"3-30", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6513", "17", "Учебный корпус №17", "", "6513"},
        {"3-31", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6523", "17", "Учебный корпус №17", "", "6523"},
        {"3-17, 3-19", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6725", "17", "Учебный корпус №17", "", "6725"},
        {"4-1", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7266", "17", "Учебный корпус №17", "", "7266"},
        {"4-2", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7271", "17", "Учебный корпус №17", "", "7271"},
        {"4-4", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7285", "17", "Учебный корпус №17", "", "7285"},
        {"4-6", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7296", "17", "Учебный корпус №17", "", "7296"},
        {"4-8", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7339", "17", "Учебный корпус №17", "", "7339"},
        {"4-9", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7350", "17", "Учебный корпус №17", "", "7350"},
        {"4-10", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7395", "17", "Учебный корпус №17", "", "7395"},
        {"4-11", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7405", "17", "Учебный корпус №17", "", "7405"},
        {"4-12", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7409", "17", "Учебный корпус №17", "", "7409"},
        {"4-13", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7427", "17", "Учебный корпус №17", "", "7427"},
        {"4-24", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7630", "17", "Учебный корпус №17", "", "7630"},
        {"4-25", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7638", "17", "Учебный корпус №17", "", "7638"},
        {"4-26", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7173", "17", "Учебный корпус №17", "", "7173"},
        {"4-27", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7182", "17", "Учебный корпус №17", "", "7182"},
        {"4-28", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7190", "17", "Учебный корпус №17", "", "7190"},
        {"4-30", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7209", "17", "Учебный корпус №17", "", "7209"},
        {"4-31", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7216", "17", "Учебный корпус №17", "", "7216"},
        {"4-33a", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7235", "17", "Учебный корпус №17", "", "7235"},
        {"4-34", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7245", "17", "Учебный корпус №17", "", "7245"},
        {"4-35", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7258", "17", "Учебный корпус №17", "", "7258"},
        {"4-36", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7186", "17", "Учебный корпус №17", "", "7186"},
        {"4-36а", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=10001", "17", "Учебный корпус №17", "", "10001"},
        {"4-7,4-8", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7313", "17", "Учебный корпус №17", "", "7313"},
        {"4-15, 4-17", "Учебный корпус №17", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7445", "17", "Учебный корпус №17", "", "7445"},
        {"0-1", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8559", "19", "Учебный корпус №19", "", "8559"},
        {"0-2", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8560", "19", "Учебный корпус №19", "", "8560"},
        {"0-2 А", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8533", "19", "Учебный корпус №19", "", "8533"},
        {"0-3", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8561", "19", "Учебный корпус №19", "", "8561"},
        {"0-5", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8540", "19", "Учебный корпус №19", "", "8540"},
        {"1-1", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8562", "19", "Учебный корпус №19", "", "8562"},
        {"1-2", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8564", "19", "Учебный корпус №19", "", "8564"},
        {"1-3", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8565", "19", "Учебный корпус №19", "", "8565"},
        {"1-4", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8574", "19", "Учебный корпус №19", "", "8574"},
        {"1-5", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8575", "19", "Учебный корпус №19", "", "8575"},
        {"1-6", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8576", "19", "Учебный корпус №19", "", "8576"},
        {"2-2-2", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9668", "19", "Учебный корпус №19", "", "9668"},
        {"2-3-1", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9670", "19", "Учебный корпус №19", "", "9670"},
        {"2-3-2", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9672", "19", "Учебный корпус №19", "", "9672"},
        {"2-4-1", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9673", "19", "Учебный корпус №19", "", "9673"},
        {"2-9-1", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9675", "19", "Учебный корпус №19", "", "9675"},
        {"2-9-2", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9676", "19", "Учебный корпус №19", "", "9676"},
        {"2-13-1", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8895", "19", "Учебный корпус №19", "", "8895"},
        {"2-13-2", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9666", "19", "Учебный корпус №19", "", "9666"},
        {"2-14-1", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8894", "19", "Учебный корпус №19", "", "8894"},
        {"2-14-2", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9667", "19", "Учебный корпус №19", "", "9667"},
        {"2-19-1", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9677", "19", "Учебный корпус №19", "", "9677"},
        {"2-19-2", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9678", "19", "Учебный корпус №19", "", "9678"},
        {"3-1", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8899", "19", "Учебный корпус №19", "", "8899"},
        {"3-2", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8900", "19", "Учебный корпус №19", "", "8900"},
        {"3-3", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8901", "19", "Учебный корпус №19", "", "8901"},
        {"3-6", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8905", "19", "Учебный корпус №19", "", "8905"},
        {"3-8", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8908", "19", "Учебный корпус №19", "", "8908"},
        {"3-9", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8910", "19", "Учебный корпус №19", "", "8910"},
        {"3-11", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8911", "19", "Учебный корпус №19", "", "8911"},
        {"3-14", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8913", "19", "Учебный корпус №19", "", "8913"},
        {"3-17", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8922", "19", "Учебный корпус №19", "", "8922"},
        {"4-3", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8935", "19", "Учебный корпус №19", "", "8935"},
        {"4-5", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8937", "19", "Учебный корпус №19", "", "8937"},
        {"4-6 актовый зал", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8931", "19", "Учебный корпус №19", "", "8931"},
        {"5-4", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8954", "19", "Учебный корпус №19", "", "8954"},
        {"5-7", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8955", "19", "Учебный корпус №19", "", "8955"},
        {"5-8", "Учебный корпус №19", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8956", "19", "Учебный корпус №19", "", "8956"},
        {"1-1 (концертный зал)", "Учебный корпус №20", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6916", "20", "Учебный корпус №20", "", "6916"},
        {"1-3 гимнастический зал", "Учебный корпус №21", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6822", "21", "Учебный корпус №21", "", "6822"},
        {"1-4 универсальный (спортивный) зал", "Учебный корпус №21", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8646", "21", "Учебный корпус №21", "", "8646"},
        {"1-5 тренажерный зал", "Учебный корпус №21", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6965", "21", "Учебный корпус №21", "", "6965"},
        {"1-22 тренажерный зал", "Учебный корпус №21", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7246", "21", "Учебный корпус №21", "", "7246"},
        {"1-24 спортивный зал", "Учебный корпус №21", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8041", "21", "Учебный корпус №21", "", "8041"},
        {"3-1", "Учебный корпус №21", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6757", "21", "Учебный корпус №21", "", "6757"},
        {"3-4", "Учебный корпус №21", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6795", "21", "Учебный корпус №21", "", "6795"},
        {"3-10", "Учебный корпус №21", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7316", "21", "Учебный корпус №21", "", "7316"},
        {"3-13", "Учебный корпус №21", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6100", "21", "Учебный корпус №21", "", "6100"},
        {"3-15", "Учебный корпус №21", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6122", "21", "Учебный корпус №21", "", "6122"},
        {"3-16", "Учебный корпус №21", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6135", "21", "Учебный корпус №21", "", "6135"},
        {"3-21", "Учебный корпус №21", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6320", "21", "Учебный корпус №21", "", "6320"},
        {"3-22 тир", "Учебный корпус №21", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=6260", "21", "Учебный корпус №21", "", "6260"},
        {"44 легкоатлетический манеж", "Учебный корпус №21", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=7112", "21", "Учебный корпус №21", "", "7112"},
        {"100 бассейн", "Учебный корпус №21", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8284", "21", "Учебный корпус №21", "", "8284"},
        {"11", "Учебный корпус №24", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8704", "24", "Учебный корпус №24", "", "8704"},
        {"12", "Учебный корпус №24", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8703", "24", "Учебный корпус №24", "", "8703"},
        {"13", "Учебный корпус №24", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8702", "24", "Учебный корпус №24", "", "8702"},
        {"14", "Учебный корпус №24", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8717", "24", "Учебный корпус №24", "", "8717"},
        {"15", "Учебный корпус №24", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8707", "24", "Учебный корпус №24", "", "8707"},
        {"21", "Учебный корпус №24", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8719", "24", "Учебный корпус №24", "", "8719"},
        {"23", "Учебный корпус №24", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8732", "24", "Учебный корпус №24", "", "8732"},
        {"24", "Учебный корпус №24", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8731", "24", "Учебный корпус №24", "", "8731"},
        {"25", "Учебный корпус №24", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8727", "24", "Учебный корпус №24", "", "8727"},
        {"28", "Учебный корпус №24", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8721", "24", "Учебный корпус №24", "", "8721"},
        {"32", "Учебный корпус №24", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8735", "24", "Учебный корпус №24", "", "8735"},
        {"34", "Учебный корпус №24", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8748", "24", "Учебный корпус №24", "", "8748"},
        {"37", "Учебный корпус №24", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8744", "24", "Учебный корпус №24", "", "8744"},
        {"38", "Учебный корпус №24", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=8737", "24", "Учебный корпус №24", "", "8737"},
        {"2-1", "административно-бытовой корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9082", "", "административно-бытовой корпус", "", "9082"},
        {"4-1", "административно-бытовой корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9809", "", "административно-бытовой корпус", "", "9809"},
        {"4-2", "административно-бытовой корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9810", "", "административно-бытовой корпус", "", "9810"},
        {"1-1", "Административный корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9947", "", "Административный корпус", "", "9947"},
        {"1-13", "Административный корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9946", "", "Административный корпус", "", "9946"},
        {"2-1", "Административный корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9944", "", "Административный корпус", "", "9944"},
        {"3-1", "Административный корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9240", "", "Административный корпус", "", "9240"},
        {"4-1", "Административный корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9069", "", "Административный корпус", "", "9069"},
        {"5-1", "Административный корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9070", "", "Административный корпус", "", "9070"},
        {"5-2", "Административный корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9239", "", "Административный корпус", "", "9239"},
        {"5-3", "Административный корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9732", "", "Административный корпус", "", "9732"},
        {"5-5", "Административный корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9771", "", "Административный корпус", "", "9771"},
        {"3-1", "Административный корпус (гинекологическое отделение)/здание главного корпуса", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9084", "", "Административный корпус (гинекологическое отделение)/здание главного корпуса", "", "9084"},
        {"3", "Административный корпус (гинекологическое отделение)/здание главного корпуса", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9384", "", "Административный корпус (гинекологическое отделение)/здание главного корпуса", "", "9384"},
        {"4", "Административный корпус (гинекологическое отделение)/здание главного корпуса", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9385", "", "Административный корпус (гинекологическое отделение)/здание главного корпуса", "", "9385"},
        {"1-8", "Анатомический корпус/нежилое здание", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9313", "", "Анатомический корпус/нежилое здание", "", "9313"},
        {"1-9", "Анатомический корпус/нежилое здание", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9574", "", "Анатомический корпус/нежилое здание", "", "9574"},
        {"1-10", "Анатомический корпус/нежилое здание", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9318", "", "Анатомический корпус/нежилое здание", "", "9318"},
        {"1-13", "Анатомический корпус/нежилое здание", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9317", "", "Анатомический корпус/нежилое здание", "", "9317"},
        {"1-15", "Анатомический корпус/нежилое здание", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9316", "", "Анатомический корпус/нежилое здание", "", "9316"},
        {"1-17", "Анатомический корпус/нежилое здание", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9315", "", "Анатомический корпус/нежилое здание", "", "9315"},
        {"1-18", "Анатомический корпус/нежилое здание", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9314", "", "Анатомический корпус/нежилое здание", "", "9314"},
        {"1-19", "Анатомический корпус/нежилое здание", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9702", "", "Анатомический корпус/нежилое здание", "", "9702"},
        {"1-20", "Анатомический корпус/нежилое здание", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9662", "", "Анатомический корпус/нежилое здание", "", "9662"},
        {"1-21", "Анатомический корпус/нежилое здание", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9320", "", "Анатомический корпус/нежилое здание", "", "9320"},
        {"2-2", "Анатомический корпус/нежилое здание", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9319", "", "Анатомический корпус/нежилое здание", "", "9319"},
        {"2-3", "Анатомический корпус/нежилое здание", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9227", "", "Анатомический корпус/нежилое здание", "", "9227"},
        {"2-4", "Анатомический корпус/нежилое здание", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9321", "", "Анатомический корпус/нежилое здание", "", "9321"},
        {"2-8 (кафедра анатомии)", "Анатомический корпус/нежилое здание", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9554", "", "Анатомический корпус/нежилое здание", "", "9554"},
        {"1.1", "Виогем", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9993", "", "Виогем", "", "9993"},
        {"2", "Виогем", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9768", "", "Виогем", "", "9768"},
        {"204", "Виогем", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9997", "", "Виогем", "", "9997"},
        {"303 (г. Алексеевка)", "Виогем", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9992", "", "Виогем", "", "9992"},
        {"313", "Виогем", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9995", "", "Виогем", "", "9995"},
        {"6-1 (кафедра общей хирургии)", "Глазное отделение", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9296", "", "Глазное отделение", "", "9296"},
        {"8-1 (кафедра общей хирургии)", "Глазное отделение", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9303", "", "Глазное отделение", "", "9303"},
        {"2-1", "Здание инфекционной больницы", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9104", "", "Здание инфекционной больницы", "", "9104"},
        {"2-2", "Здание инфекционной больницы", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9105", "", "Здание инфекционной больницы", "", "9105"},
        {"2-3 (кафедра госпитальной терапии)", "Здание инфекционной больницы", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9494", "", "Здание инфекционной больницы", "", "9494"},
        {"5", "Здание инфекционной больницы", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9376", "", "Здание инфекционной больницы", "", "9376"},
        {"1-1", "Здание поликлиники", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9071", "", "Здание поликлиники", "", "9071"},
        {"1-2", "Здание поликлиники", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9340", "", "Здание поликлиники", "", "9340"},
        {"1-1 (кафедра патологии)", "Здание судебной медицины", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9327", "", "Здание судебной медицины", "", "9327"},
        {"1-3", "Здание учебных мастерских (Преображенская, 38 б)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9704", "", "Здание учебных мастерских (Преображенская, 38 б)", "", "9704"},
        {"1-6", "Здание учебных мастерских (Преображенская, 38 б)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9683", "", "Здание учебных мастерских (Преображенская, 38 б)", "", "9683"},
        {"1-7", "Здание учебных мастерских (Преображенская, 38 б)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9684", "", "Здание учебных мастерских (Преображенская, 38 б)", "", "9684"},
        {"1-8", "Здание учебных мастерских (Преображенская, 38 б)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9685", "", "Здание учебных мастерских (Преображенская, 38 б)", "", "9685"},
        {"1-9", "Здание учебных мастерских (Преображенская, 38 б)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9679", "", "Здание учебных мастерских (Преображенская, 38 б)", "", "9679"},
        {"1-10", "Здание учебных мастерских (Преображенская, 38 б)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9680", "", "Здание учебных мастерских (Преображенская, 38 б)", "", "9680"},
        {"1-19", "Здание учебных мастерских (Преображенская, 38 б)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9681", "", "Здание учебных мастерских (Преображенская, 38 б)", "", "9681"},
        {"2-1", "Здание учебных мастерских (Преображенская, 38 б)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9692", "", "Здание учебных мастерских (Преображенская, 38 б)", "", "9692"},
        {"2-2", "Здание учебных мастерских (Преображенская, 38 б)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9697", "", "Здание учебных мастерских (Преображенская, 38 б)", "", "9697"},
        {"2-3", "Здание учебных мастерских (Преображенская, 38 б)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9688", "", "Здание учебных мастерских (Преображенская, 38 б)", "", "9688"},
        {"2-4", "Здание учебных мастерских (Преображенская, 38 б)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9695", "", "Здание учебных мастерских (Преображенская, 38 б)", "", "9695"},
        {"2-7", "Здание учебных мастерских (Преображенская, 38 б)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9696", "", "Здание учебных мастерских (Преображенская, 38 б)", "", "9696"},
        {"2-8", "Здание учебных мастерских (Преображенская, 38 б)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9693", "", "Здание учебных мастерских (Преображенская, 38 б)", "", "9693"},
        {"2-9", "Здание учебных мастерских (Преображенская, 38 б)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9686", "", "Здание учебных мастерских (Преображенская, 38 б)", "", "9686"},
        {"2-10", "Здание учебных мастерских (Преображенская, 38 б)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9687", "", "Здание учебных мастерских (Преображенская, 38 б)", "", "9687"},
        {"2-11", "Здание учебных мастерских (Преображенская, 38 б)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9694", "", "Здание учебных мастерских (Преображенская, 38 б)", "", "9694"},
        {"2-12", "Здание учебных мастерских (Преображенская, 38 б)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9689", "", "Здание учебных мастерских (Преображенская, 38 б)", "", "9689"},
        {"2-16", "Здание учебных мастерских (Преображенская, 38 б)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9690", "", "Здание учебных мастерских (Преображенская, 38 б)", "", "9690"},
        {"2-17", "Здание учебных мастерских (Преображенская, 38 б)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9691", "", "Здание учебных мастерских (Преображенская, 38 б)", "", "9691"},
        {"0-1 (кафедра педиатрии)", "Клинико-диагностический центр", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9322", "", "Клинико-диагностический центр", "", "9322"},
        {"0-2 (кафедра педиатрии)", "Клинико-диагностический центр", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9323", "", "Клинико-диагностический центр", "", "9323"},
        {"0-33", "Клинико-диагностический центр", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9565", "", "Клинико-диагностический центр", "", "9565"},
        {"0-35", "Клинико-диагностический центр", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9491", "", "Клинико-диагностический центр", "", "9491"},
        {"0-36", "Клинико-диагностический центр", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9980", "", "Клинико-диагностический центр", "", "9980"},
        {"3-1", "Клинико-диагностический центр", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9492", "", "Клинико-диагностический центр", "", "9492"},
        {"3-2", "Клинико-диагностический центр", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9493", "", "Клинико-диагностический центр", "", "9493"},
        {"26", "Клинико-диагностический центр", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9354", "", "Клинико-диагностический центр", "", "9354"},
        {"33", "Клинико-диагностический центр", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9324", "", "Клинико-диагностический центр", "", "9324"},
        {"35 (кафедра педиатрии)", "Клинико-диагностический центр", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9562", "", "Клинико-диагностический центр", "", "9562"},
        {"37", "Клинико-диагностический центр", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9355", "", "Клинико-диагностический центр", "", "9355"},
        {"37 (кафедра педиатрии)", "Клинико-диагностический центр", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9566", "", "Клинико-диагностический центр", "", "9566"},
        {"38", "Клинико-диагностический центр", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9356", "", "Клинико-диагностический центр", "", "9356"},
        {"218", "Клинико-диагностический центр", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9977", "", "Клинико-диагностический центр", "", "9977"},
        {"4-1", "лабораторно-производственный корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9171", "", "лабораторно-производственный корпус", "", "9171"},
        {"1", "Лабораторно-тепличный комплекс", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9550", "", "Лабораторно-тепличный комплекс", "", "9550"},
        {"3-1 (кафедра госпитальной терапии)", "Лечебно-диагностический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9245", "", "Лечебно-диагностический корпус", "", "9245"},
        {"1.1", "МБОУ \"СОШ № 4\"", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9993", "", "МБОУ \"СОШ № 4\"", "", "9993"},
        {"2", "МБОУ \"СОШ № 4\"", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9768", "", "МБОУ \"СОШ № 4\"", "", "9768"},
        {"204", "МБОУ \"СОШ № 4\"", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9997", "", "МБОУ \"СОШ № 4\"", "", "9997"},
        {"303 (г. Алексеевка)", "МБОУ \"СОШ № 4\"", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9992", "", "МБОУ \"СОШ № 4\"", "", "9992"},
        {"313", "МБОУ \"СОШ № 4\"", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9995", "", "МБОУ \"СОШ № 4\"", "", "9995"},
        {"1-1", "МЦСИ нежилое здание", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9259", "", "МЦСИ нежилое здание", "", "9259"},
        {"1-2", "МЦСИ нежилое здание", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9260", "", "МЦСИ нежилое здание", "", "9260"},
        {"2-1", "МЦСИ нежилое здание", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9261", "", "МЦСИ нежилое здание", "", "9261"},
        {"2-2", "МЦСИ нежилое здание", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9262", "", "МЦСИ нежилое здание", "", "9262"},
        {"1-1", "нежилое здание", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9153", "", "нежилое здание", "", "9153"},
        {"1-2", "нежилое здание", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9156", "", "нежилое здание", "", "9156"},
        {"1-3", "нежилое здание", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9154", "", "нежилое здание", "", "9154"},
        {"1", "нежилое здание", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9155", "", "нежилое здание", "", "9155"},
        {"1-1 зал греко-римской борьбы", "Общежития №№1-3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9500", "", "Общежития №№1-3", "", "9500"},
        {"1.1", "ОГБУЗ \"Старооскольский центр психиатрии и психиатрии-наркологии\"", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9993", "", "ОГБУЗ \"Старооскольский центр психиатрии и психиатрии-наркологии\"", "", "9993"},
        {"2", "ОГБУЗ \"Старооскольский центр психиатрии и психиатрии-наркологии\"", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9768", "", "ОГБУЗ \"Старооскольский центр психиатрии и психиатрии-наркологии\"", "", "9768"},
        {"204", "ОГБУЗ \"Старооскольский центр психиатрии и психиатрии-наркологии\"", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9997", "", "ОГБУЗ \"Старооскольский центр психиатрии и психиатрии-наркологии\"", "", "9997"},
        {"303 (г. Алексеевка)", "ОГБУЗ \"Старооскольский центр психиатрии и психиатрии-наркологии\"", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9992", "", "ОГБУЗ \"Старооскольский центр психиатрии и психиатрии-наркологии\"", "", "9992"},
        {"313", "ОГБУЗ \"Старооскольский центр психиатрии и психиатрии-наркологии\"", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9995", "", "ОГБУЗ \"Старооскольский центр психиатрии и психиатрии-наркологии\"", "", "9995"},
        {"4-1", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (глазной корпус) - 8", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9044", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (глазной корпус) - 8", "", "9044"},
        {"4-2", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (глазной корпус) - 8", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9045", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (глазной корпус) - 8", "", "9045"},
        {"5-1", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (глазной корпус) - 8", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9237", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (глазной корпус) - 8", "", "9237"},
        {"5-2", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (глазной корпус) - 8", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9238", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (глазной корпус) - 8", "", "9238"},
        {"21", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (глазной корпус) - 8", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9348", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (глазной корпус) - 8", "", "9348"},
        {"22", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (глазной корпус) - 8", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9347", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (глазной корпус) - 8", "", "9347"},
        {"2-1", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (кардиохирургический центр)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9229", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (кардиохирургический центр)", "", "9229"},
        {"3-1 (кафедра госпитальной хирургии)", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (кардиохирургический центр)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9230", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (кардиохирургический центр)", "", "9230"},
        {"3-2 (кафедра госпитальной хирургии)", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (кардиохирургический центр)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9285", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (кардиохирургический центр)", "", "9285"},
        {"1-2 (кафедра патологии)", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (патологоанатомический корпус)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9535", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (патологоанатомический корпус)", "", "9535"},
        {"2-1", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (патологоанатомический корпус)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9058", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (патологоанатомический корпус)", "", "9058"},
        {"2-2", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (патологоанатомический корпус)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9059", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (патологоанатомический корпус)", "", "9059"},
        {"2", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (патологоанатомический корпус)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9057", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (патологоанатомический корпус)", "", "9057"},
        {"0-1", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9055", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра)", "", "9055"},
        {"0-2", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9060", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра)", "", "9060"},
        {"0-3", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9061", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра)", "", "9061"},
        {"1-1", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9345", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра)", "", "9345"},
        {"1-3", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9064", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра)", "", "9064"},
        {"1-4 (кафедра акушерства и гинекологии)", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9065", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра)", "", "9065"},
        {"1-5(кафедра акушерства и гинекологии)", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9066", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра)", "", "9066"},
        {"1-6 (кафедра акушерства и гинекологии)", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9286", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра)", "", "9286"},
        {"1-7 (кафедра акушерства и гинекологии)", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9287", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра)", "", "9287"},
        {"38", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9062", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра)", "", "9062"},
        {"38", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9063", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра)", "", "9063"},
        {"1-1", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра) - поликлиника", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9232", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра) - поликлиника", "", "9232"},
        {"1-2", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра) - поликлиника", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9231", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (пристроенное здание перинатального центра) - поликлиника", "", "9231"},
        {"1-1 (кафедра хирургической стоматологии)", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9233", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 4", "", "9233"},
        {"1-2 (кафедра хирургической стоматологии)", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9234", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 4", "", "9234"},
        {"1-3", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9235", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 4", "", "9235"},
        {"2-1 (кафедра госпитальной хирургии)", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9644", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 4", "", "9644"},
        {"3-1", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 4", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9236", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 4", "", "9236"},
        {"1-1", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9625", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "", "9625"},
        {"1-2 (кафедра госпитальной терапии)", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9626", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "", "9626"},
        {"1-3", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9735", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "", "9735"},
        {"1-3 (кафедра госпитальной терапии)", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9627", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "", "9627"},
        {"1-4", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9658", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "", "9658"},
        {"2-1 (кафедра госпитальной терапии)", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9034", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "", "9034"},
        {"2-2 (кафедра госпитальной терапии)", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9279", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "", "9279"},
        {"2-4 (кафедра госпитальной терапии)", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9564", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "", "9564"},
        {"Учебная комната №2", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9035", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "", "9035"},
        {"3-1", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9036", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "", "9036"},
        {"3-1", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9975", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "", "9975"},
        {"3-3", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9266", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "", "9266"},
        {"3-4", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9267", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "", "9267"},
        {"3", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9041", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "", "9041"},
        {"4-1 (кафедра госпитальной терапии)", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9037", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "", "9037"},
        {"4-2", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9038", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "", "9038"},
        {"5-1 (кафедра госпитальной терапии)", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9043", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "", "9043"},
        {"5-2 (кафедра госпитальной терапии)", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9040", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "", "9040"},
        {"5-4 (кафедра госпитальной терапии)", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9042", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (терапевтический корпус) - 5", "", "9042"},
        {"1-5 (кафедра хир. стоматологии)", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический корпус) - 3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9033", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический корпус) - 3", "", "9033"},
        {"2-1 (кафедра хир. стоматологии)", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический корпус) - 3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9273", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический корпус) - 3", "", "9273"},
        {"2-1 (нефрология )", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический корпус) - 3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9274", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический корпус) - 3", "", "9274"},
        {"20", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический корпус) - 3", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9353", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический корпус) - 3", "", "9353"},
        {"1-1", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9976", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "", "9976"},
        {"2-1", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9047", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "", "9047"},
        {"2-1", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9050", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "", "9050"},
        {"2-2", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9048", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "", "9048"},
        {"2-3", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9049", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "", "9049"},
        {"2-3", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9051", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "", "9051"},
        {"2-4", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9053", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "", "9053"},
        {"2-6", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9054", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "", "9054"},
        {"2-10 (ординатура)", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9607", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "", "9607"},
        {"2-11 (ординатура)", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9608", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "", "9608"},
        {"2-12 (ординатура)", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9609", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "", "9609"},
        {"2-13 (ординатура)", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9610", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "", "9610"},
        {"3-1 (кафедра госпитальной хирургии)", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9281", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "", "9281"},
        {"3-2 (кафедра госпитальной хирургии)", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9282", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "", "9282"},
        {"3-10 (ординатура)", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9611", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "", "9611"},
        {"4-2", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9052", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "", "9052"},
        {"4-3", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9283", "", "ОГБУЗ «Белгородская областная клиническая больница Святителя Иоасафа» (хирургический/гематологический корпус) - 9", "", "9283"},
        {"1-1", "ОГБУЗ КВД нежилое здание (лечебно-санитарное)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9241", "", "ОГБУЗ КВД нежилое здание (лечебно-санитарное)", "", "9241"},
        {"2-3", "ОГБУЗ КВД нежилое здание (лечебно-санитарное)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9078", "", "ОГБУЗ КВД нежилое здание (лечебно-санитарное)", "", "9078"},
        {"2", "ОГБУЗ КВД нежилое здание (лечебно-санитарное)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9077", "", "ОГБУЗ КВД нежилое здание (лечебно-санитарное)", "", "9077"},
        {"2-1", "Отделение женской консультации", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9293", "", "Отделение женской консультации", "", "9293"},
        {"3", "Отделение женской консультации", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9381", "", "Отделение женской консультации", "", "9381"},
        {"27", "Отделение женской консультации", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9382", "", "Отделение женской консультации", "", "9382"},
        {"34", "Отделение женской консультации", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9383", "", "Отделение женской консультации", "", "9383"},
        {"37", "Перинатальный центр", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9295", "", "Перинатальный центр", "", "9295"},
        {"38", "Перинатальный центр", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9294", "", "Перинатальный центр", "", "9294"},
        {"402", "Перинатальный центр", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9380", "", "Перинатальный центр", "", "9380"},
        {"2-1", "Поликлиника №7", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9272", "", "Поликлиника №7", "", "9272"},
        {"1-1", "Поликлиника/здание хирургического корпуса", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9085", "", "Поликлиника/здание хирургического корпуса", "", "9085"},
        {"6-1", "Поликлиника/здание хирургического корпуса", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9086", "", "Поликлиника/здание хирургического корпуса", "", "9086"},
        {"6-2", "Поликлиника/здание хирургического корпуса", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9087", "", "Поликлиника/здание хирургического корпуса", "", "9087"},
        {"1", "Поликлиника/нежилое здание (лечебно-санитарное)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9073", "", "Поликлиника/нежилое здание (лечебно-санитарное)", "", "9073"},
        {"2", "Поликлиника/нежилое здание (лечебно-санитарное)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9075", "", "Поликлиника/нежилое здание (лечебно-санитарное)", "", "9075"},
        {"1-1", "Терапевтический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9177", "", "Терапевтический корпус", "", "9177"},
        {"1-2", "Терапевтический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9179", "", "Терапевтический корпус", "", "9179"},
        {"1-3 (кафедра нервных болезней)", "Терапевтический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9178", "", "Терапевтический корпус", "", "9178"},
        {"1-4 (кафедра нервных болезней)", "Терапевтический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9176", "", "Терапевтический корпус", "", "9176"},
        {"1-5", "Терапевтический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9175", "", "Терапевтический корпус", "", "9175"},
        {"3-1", "Терапевтический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9183", "", "Терапевтический корпус", "", "9183"},
        {"3-2", "Терапевтический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9265", "", "Терапевтический корпус", "", "9265"},
        {"5-17", "Терапевтический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9184", "", "Терапевтический корпус", "", "9184"},
        {"7-1", "Терапевтический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9981", "", "Терапевтический корпус", "", "9981"},
        {"20", "Терапевтический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9174", "", "Терапевтический корпус", "", "9174"},
        {"23", "Терапевтический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9173", "", "Терапевтический корпус", "", "9173"},
        {"62", "Терапевтический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9515", "", "Терапевтический корпус", "", "9515"},
        {"63", "Терапевтический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9371", "", "Терапевтический корпус", "", "9371"},
        {"1-2", "Терапевтический корпус (нежилое здание)", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9072", "", "Терапевтический корпус (нежилое здание)", "", "9072"},
        {"Учебная комната 1", "Терапевтическое отделение", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9311", "", "Терапевтическое отделение", "", "9311"},
        {"2-1 (кафедра пропедевтики внут. болезней)", "Хирургический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9269", "", "Хирургический корпус", "", "9269"},
        {"3-1 (кафедра общей хирургии)", "Хирургический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9186", "", "Хирургический корпус", "", "9186"},
        {"3-2 (кафедра общей хирургии)", "Хирургический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9189", "", "Хирургический корпус", "", "9189"},
        {"3-3 (кафедра общей хирургии)", "Хирургический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9188", "", "Хирургический корпус", "", "9188"},
        {"4-1 (кафедра общей хирургии)", "Хирургический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9289", "", "Хирургический корпус", "", "9289"},
        {"4-1 (кафедра общей хирургии)", "Хирургический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9307", "", "Хирургический корпус", "", "9307"},
        {"5-2", "Хирургический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9191", "", "Хирургический корпус", "", "9191"},
        {"5-17", "Хирургический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9190", "", "Хирургический корпус", "", "9190"},
        {"6-1", "Хирургический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9192", "", "Хирургический корпус", "", "9192"},
        {"6-2", "Хирургический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9193", "", "Хирургический корпус", "", "9193"},
        {"6-3", "Хирургический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9194", "", "Хирургический корпус", "", "9194"},
        {"6-4", "Хирургический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9268", "", "Хирургический корпус", "", "9268"},
        {"8-1", "Хирургический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9195", "", "Хирургический корпус", "", "9195"},
        {"8-2", "Хирургический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9196", "", "Хирургический корпус", "", "9196"},
        {"9-1", "Хирургический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9197", "", "Хирургический корпус", "", "9197"},
        {"9-2", "Хирургический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9198", "", "Хирургический корпус", "", "9198"},
        {"18", "Хирургический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9199", "", "Хирургический корпус", "", "9199"},
        {"18", "Хирургический корпус", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9200", "", "Хирургический корпус", "", "9200"},
        {"2-1", "Хирургический корпус, лечебный корпус терапевтического профиля", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9247", "", "Хирургический корпус, лечебный корпус терапевтического профиля", "", "9247"},
        {"2-2", "Хирургический корпус, лечебный корпус терапевтического профиля", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9248", "", "Хирургический корпус, лечебный корпус терапевтического профиля", "", "9248"},
        {"2-3", "Хирургический корпус, лечебный корпус терапевтического профиля", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9249", "", "Хирургический корпус, лечебный корпус терапевтического профиля", "", "9249"},
        {"3-1", "Хирургический корпус, лечебный корпус терапевтического профиля", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9250", "", "Хирургический корпус, лечебный корпус терапевтического профиля", "", "9250"},
        {"3-2", "Хирургический корпус, лечебный корпус терапевтического профиля", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9251", "", "Хирургический корпус, лечебный корпус терапевтического профиля", "", "9251"},
        {"3-3", "Хирургический корпус, лечебный корпус терапевтического профиля", "https://bsuedu.ru/bsu/education/schedule/auditories/index.php?auditory=9252", "", "Хирургический корпус, лечебный корпус терапевтического профиля", "", "9252"}
    };

    private static final Locale RU = new Locale("ru", "RU");
    private static final Pattern SCHEDULE_BUILDING_NUMBER = Pattern.compile(
            "(?iu)^(?:(?:учебный\\s+)?корпус\\s*)?№?\\s*(\\d{1,3})(?:\\s*\\(УСК\\s+часть\\s*\\d+\\))?$");

    static int totalCount() { return DATA.length; }

    static int urlCount() {
        int count = 0;
        for (String[] row : DATA) {
            if (row.length > 2 && row[2] != null && !row[2].trim().isEmpty()) count++;
        }
        return count;
    }

    static String find(String room, String building) {
        String roomKey = normalizeRoom(room);
        String buildingGroupKey = normalizeGroup(building);
        String buildingNumberKey = normalizeBuilding(building);
        if (roomKey.isEmpty()) return "";

        String singleExactUrl = "";
        int exactCount = 0;

        for (String[] row : DATA) {
            if (!normalizeRoom(row[0]).equals(roomKey)) continue;
            String rowGroupKey = normalizeGroup(row[1]);
            String rowBuildingNumberKey = normalizeBuilding(row[1]);
            boolean buildingOk = buildingGroupKey.isEmpty()
                    || rowGroupKey.equals(buildingGroupKey)
                    || (!buildingNumberKey.isEmpty() && rowBuildingNumberKey.equals(buildingNumberKey));
            if (!buildingOk) continue;
            exactCount++;
            if (singleExactUrl.isEmpty()) singleExactUrl = row[2] == null ? "" : row[2];
            if (!buildingGroupKey.isEmpty() || !buildingNumberKey.isEmpty()) return singleExactUrl;
        }

        return exactCount == 1 ? singleExactUrl : "";
    }

    static String[][] candidates(String room) {
        String roomKey = normalizeRoom(room);
        if (roomKey.isEmpty()) return new String[0][0];
        ArrayList<String[]> out = new ArrayList<>();
        for (String[] row : DATA) {
            if (normalizeRoom(row[0]).equals(roomKey)) {
                out.add(compactRow(row));
            }
        }
        Collections.sort(out, (a, b) -> compareRoomNumbers(a[0], b[0]));
        return out.toArray(new String[0][0]);
    }

    static String[][] scheduleCandidates(String room, String building) {
        String roomKey = scheduleRoomKey(room);
        if (roomKey.isEmpty()) return new String[0][0];

        String rawBuilding = scheduleLabel(building);
        String buildingKey = normalizeGroup(rawBuilding);
        Matcher number = SCHEDULE_BUILDING_NUMBER.matcher(rawBuilding);
        String buildingNumber = number.matches() ? number.group(1) : "";
        LinkedHashMap<String, String[]> matches = matchScheduleRoom(roomKey, buildingKey, buildingNumber);
        if (matches.isEmpty() && (roomKey.contains(",") || roomKey.contains(";"))) {
            for (String part : roomKey.split("[,;]", -1)) {
                LinkedHashMap<String, String[]> separate = matchScheduleRoom(part, buildingKey, buildingNumber);
                if (separate.isEmpty()) return new String[0][0];
                matches.putAll(separate);
            }
        }
        return matches.values().toArray(new String[0][0]);
    }

    private static LinkedHashMap<String, String[]> matchScheduleRoom(String roomKey, String buildingKey,
                                                                     String buildingNumber) {
        LinkedHashMap<String, String[]> matches = new LinkedHashMap<>();
        ArrayList<String[]> rows = Index.rooms.get(roomKey);
        if (rows == null) return matches;
        for (String[] row : rows) {
            String name = normalizeGroup(scheduleLabel(safe(row, 4)));
            boolean matchingNumber = !buildingNumber.isEmpty() && buildingNumber.equals(safe(row, 3))
                    && name.equals("учебный корпус " + buildingNumber);
            if (!buildingKey.isEmpty() && !matchingNumber && !buildingKey.equals(name)
                    && !buildingKey.equals(normalizeGroup(scheduleLabel(row[1])))) continue;
            String url = safe(row, 2);
            if (!url.isEmpty()) matches.put(url, compactRow(row));
        }
        return matches;
    }

    private static final Pattern ROOM_PREFIX = Pattern.compile("^(?:аудитория|ауд\\.?)(?=\\s|:|№)\\s*[:№]?\\s*");
    private static final Pattern SPACES = Pattern.compile("\\s+");
    private static final Pattern GROUP_EXTRA = Pattern.compile("[^0-9a-zа-я./,() -]+");
    private static final Pattern CAMPUS = Pattern.compile("(?iu)^учебный корпус\\s*№?\\s*(\\d{1,3})(?:\\D|$)");
    private static final Pattern ROOM_PARTS = Pattern.compile("(\\d+)(?:[-/](\\d+))?");

    private static String scheduleRoomKey(String value) {
        String name = scheduleLabel(value).toLowerCase(RU).replace('ё', 'е');
        name = ROOM_PREFIX.matcher(name).replaceFirst("");
        if (name.startsWith("№")) name = name.substring(1);
        return SPACES.matcher(name).replaceAll("");
    }

    private static String scheduleLabel(String value) {
        return value == null ? "" : value.replace('\u00a0', ' ').replace('\u202f', ' ')
                .replace('–', '-').replace('—', '-').replace('−', '-')
                .replace('‐', '-').replace('‑', '-').trim();
    }

    /** Normalize the catalog once. Keep distinct buildings even if their links are shared. */
    private static final class Index {
        static final LinkedHashMap<String, ArrayList<String[]>> rooms = new LinkedHashMap<>();
        static final LinkedHashMap<String, ArrayList<String[]>> buildings = new LinkedHashMap<>();
        static final String[] names;

        static {
            for (String[] row : DATA) {
                add(rooms, scheduleRoomKey(row[0]), row);
                add(buildings, normalizeGroup(row[1]), row);
            }
            ArrayList<String> labels = new ArrayList<>();
            for (ArrayList<String[]> rows : buildings.values()) labels.add(rows.get(0)[1].trim());
            Collections.sort(labels, (a, b) -> {
                int order = buildingNumber(a) - buildingNumber(b);
                return order != 0 ? order : a.compareToIgnoreCase(b);
            });
            names = labels.toArray(new String[0]);
        }

        private static void add(LinkedHashMap<String, ArrayList<String[]>> map, String key, String[] row) {
            if (key.isEmpty()) return;
            ArrayList<String[]> rows = map.get(key);
            if (rows == null) {
                rows = new ArrayList<>();
                map.put(key, rows);
            }
            rows.add(row);
        }
    }

    static String[] buildings() {
        return Index.names.clone();
    }

    static String[][] roomsForBuilding(String building) {
        String groupKey = normalizeGroup(building);
        ArrayList<String[]> out = new ArrayList<>();
        HashSet<String> seen = new HashSet<>();
        if (groupKey.isEmpty()) {
            for (String[] row : DATA) addRoom(out, seen, normalizeGroup(row[1]), row);
        } else {
            ArrayList<String[]> rows = Index.buildings.get(groupKey);
            if (rows != null) for (String[] row : rows) addRoom(out, seen, groupKey, row);
        }
        Collections.sort(out, (a, b) -> compareRoomNumbers(a[0], b[0]));
        return out.toArray(new String[0][0]);
    }

    private static void addRoom(ArrayList<String[]> out, HashSet<String> seen, String key, String[] row) {
        if (seen.add(normalizeRoom(row[0]) + "|" + key + "|" + row[2])) out.add(compactRow(row));
    }

    static String[][] search(String query, int limit) {
        String q = query == null ? "" : query.trim().toLowerCase(RU).replace('ё', 'е');
        String roomKey = normalizeRoom(q);
        String buildingKey = normalizeGroup(q);
        ArrayList<String[]> out = new ArrayList<>();
        for (String[] row : DATA) {
            String visible = (row[0] + " " + row[1] + " " + safe(row, 4) + " " + safe(row, 5)).toLowerCase(RU).replace('ё', 'е');
            String audKey = normalizeRoom(row[0]);
            boolean match = q.isEmpty()
                    || visible.contains(q)
                    || audKey.contains(roomKey)
                    || (!roomKey.isEmpty() && roomKey.contains(audKey))
                    || (!buildingKey.isEmpty() && normalizeGroup(row[1]).contains(buildingKey));
            if (match) {
                out.add(compactRow(row));
                if (limit > 0 && out.size() >= limit) break;
            }
        }
        return out.toArray(new String[0][0]);
    }

    private static String[] compactRow(String[] row) {
        String address = safe(row, 5);
        String info = address.isEmpty() ? safe(row, 4) : address;
        return new String[]{row[0], row[1], row[2], info, safe(row, 6)};
    }

    private static String safe(String[] row, int index) {
        if (row == null || index < 0 || index >= row.length || row[index] == null) return "";
        return row[index].trim();
    }
    private static int buildingNumber(String value) {
        Matcher number = CAMPUS.matcher(value);
        return number.find() ? Integer.parseInt(number.group(1)) : 9999;
    }


    private static int compareRoomNumbers(String left, String right) {
        String a = normalizeRoom(left);
        String b = normalizeRoom(right);
        int[] pa = roomParts(a);
        int[] pb = roomParts(b);
        if (pa[0] != pb[0]) return pa[0] - pb[0];
        if (pa[1] != pb[1]) return pa[1] - pb[1];
        return a.compareTo(b);
    }
    private static int[] roomParts(String value) {
        int first = 99999;
        int second = 99999;

        Matcher m = ROOM_PARTS.matcher(value == null ? "" : value);

        if (m.find()) {
            try { first = Integer.parseInt(m.group(1)); } catch (Exception ignored) {}
            try {
                if (m.group(2) != null) second = Integer.parseInt(m.group(2));
            } catch (Exception ignored) {}
        }

        return new int[]{first, second};
    }
    private static final Pattern ROOM_EXTRA = Pattern.compile("аудитория|ауд\\.?|\\([^)]*\\)|[^0-9a-zа-я./-]+");

    private static String normalizeRoom(String value) {
        return ROOM_EXTRA.matcher(scheduleLabel(value).toLowerCase(RU).replace('ё', 'е')).replaceAll("");
    }
    private static String normalizeBuilding(String value) {
        if (value == null) return "";
        String raw = value.toLowerCase(RU)
                .replace('ё', 'е')
                .replace("№", " ")
                .replaceAll("\\s+", " ")
                .trim();

        if (raw.matches("\\d{1,3}")) {
            return raw;
        }

        Matcher explicit = Pattern
                .compile("(?i)(?:учебный\\s+)?корпус\\s*(\\d{1,3})")
                .matcher(raw);

        if (explicit.find()) {
            return explicit.group(1).trim();
        }

        return raw.replaceAll("(?i)учебный", "")
                .replaceAll("(?i)корпус", "")
                .replaceAll("[^0-9a-zа-я./ -]+", "")
                .replaceAll("\\s+", " ")
                .trim();
    }


    private static String normalizeGroup(String value) {
        String name = scheduleLabel(value).toLowerCase(RU).replace('ё', 'е').replace('№', ' ');
        return GROUP_EXTRA.matcher(SPACES.matcher(name).replaceAll(" ")).replaceAll("").trim();
    }
}
