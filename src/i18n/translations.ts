export type AppLanguage = 'vi' | 'en';

export interface Translations {
  nav: {
    control: string;
    diagnostics: string;
    settings: string;
  };
  bt: {
    connectBtn: string;
    connecting: string;
    notConnected: string;
    localPreview: string;
    rfcommReady: string;
    stopLatched: string;
    manageLink: string;
    selectDevice: string;
    modalTitle: string;
    modalSubtitleMock: string;
    modalSubtitleReal: string;
    connect: string;
    disconnect: string;
    pairing: string;
    safetyRule: string;
    ledDisconnected: string;
    ledConnected: string;
  };
  controls: {
    splitPads: string;
    splitSticks: string;
    throttleTitle: string;
    throttleSub: string;
    steeringTitle: string;
    steeringSub: string;
    forward: string;
    reverse: string;
    left: string;
    right: string;
    keysThrottle: string;
    keysSteering: string;
    emergencyStop: string;
    channelSetpoints: string;
    leftGroup: string;
    rightGroup: string;
    motorSpeed: string;
    profilePrecision: string;
    profileNormal: string;
    profileSport: string;
    profileMax: string;
    speedometerTitle: string;
    gearboxTitle: string;
    shiftUp: string;
    shiftDown: string;
    gearPrefix: string;
    limitLabel: string;
    roadStandby: string;
    roadForward: string;
    roadReverse: string;
    roadTurnLeft: string;
    roadTurnRight: string;
    roadStopped: string;
  };
  diagnostics: {
    title: string;
    sendHeartbeat: string;
    transport: string;
    protocolAdapter: string;
    targetFirmware: string;
    watchdogState: string;
    framesCounter: string;
    lastAck: string;
    none: string;
    faultSimTitle: string;
    simLinkDrop: string;
    injectProtoErr: string;
    benchTestTitle: string;
    benchTestDesc: string;
    safetyInterlockLabel: string;
    safetyInterlockText: string;
    pulseLeft: string;
    pulsingLeft: string;
    pulseRight: string;
    pulsingRight: string;
    protocolBoundaryNote: string;
    eventLogTitle: string;
    eventLogDesc: string;
    filterAll: string;
    filterLink: string;
    filterDrive: string;
    filterSafety: string;
    filterErrors: string;
    clear: string;
    emptyLogs: string;
  };
  settings: {
    title: string;
    languageLabel: string;
    languageVi: string;
    languageEn: string;
    defaultInterface: string;
    trimLabel: string;
    trimBalanced: string;
    trimBiasLeft: string;
    trimBiasRight: string;
    trimLeftEnd: string;
    trimRightEnd: string;
    centerTrim: string;
    trimDesc: string;
    profileCeilingsTitle: string;
    profileCeilingsDesc: string;
    profilePrecisionDesc: string;
    profileNormalDesc: string;
    profileSportDesc: string;
    activeTag: string;
    rememberDevice: string;
    safetyInvariant: string;
    resetPrefs: string;
    devCredit: string;
  };
  statusLabels: {
    profile: string;
    watchdog: string;
    trim: string;
    centered: string;
  };
}

export const TRANSLATIONS: Record<AppLanguage, Translations> = {
  vi: {
    nav: {
      control: 'Điều khiển',
      diagnostics: 'Chẩn đoán',
      settings: 'Cài đặt',
    },
    bt: {
      connectBtn: 'Kết nối BT',
      connecting: 'Đang kết nối...',
      notConnected: 'Chưa kết nối',
      localPreview: 'Mô phỏng cục bộ',
      rfcommReady: 'RFCOMM SPP Sẵn sàng',
      stopLatched: 'Đã khóa STOP',
      manageLink: 'Quản lý BT',
      selectDevice: 'Chọn HC-05',
      modalTitle: 'Bluetooth Classic (SPP)',
      modalSubtitleMock: 'Đang chạy giả lập HC-05 RFCOMM để kiểm thử giao diện',
      modalSubtitleReal: 'Chọn module HC-05 đã ghép đôi',
      connect: 'Kết nối',
      disconnect: 'Ngắt kết nối',
      pairing: 'Đang ghép...',
      safetyRule:
        'Quy tắc an toàn: Khi kết nối hoặc kết nối lại, xe luôn khởi tạo ở trạng thái STOP (L: 0, R: 0).',
      ledDisconnected: 'Chưa BT',
      ledConnected: 'Đã BT',
    },
    controls: {
      splitPads: 'Nút tách đôi',
      splitSticks: 'Cần gạt đôi',
      throttleTitle: 'Tiến / Lùi',
      throttleSub: 'Động cơ chính',
      steeringTitle: 'Rẽ Trái / Phải',
      steeringSub: 'Điều hướng lái',
      forward: 'TIẾN',
      reverse: 'LÙI',
      left: 'TRÁI',
      right: 'PHẢI',
      keysThrottle: 'Phím: W / S hoặc ↑ / ↓',
      keysSteering: 'Phím: A / D hoặc ← / →',
      emergencyStop: 'DỪNG KHẨN CẤP',
      channelSetpoints: 'Mô phỏng đường & Lực kéo',
      leftGroup: 'Nhóm Trái',
      rightGroup: 'Nhóm Phải',
      motorSpeed: 'Tốc độ',
      profilePrecision: 'Chậm',
      profileNormal: 'Chuẩn',
      profileSport: 'Nhanh',
      profileMax: 'Tối đa',
      speedometerTitle: 'Đồng hồ tốc độ',
      gearboxTitle: 'Cần số',
      shiftUp: 'Lên số',
      shiftDown: 'Về số',
      gearPrefix: 'Số',
      limitLabel: 'Giới hạn',
      roadStandby: 'ĐANG ĐỨNG YÊN',
      roadForward: 'ĐANG TIẾN',
      roadReverse: 'ĐANG LÙI',
      roadTurnLeft: 'RẼ TRÁI',
      roadTurnRight: 'RẼ PHẢI',
      roadStopped: 'ĐÃ KHÓA STOP',
    },
    diagnostics: {
      title: 'Chẩn đoán kết nối',
      sendHeartbeat: 'Gửi Heartbeat',
      transport: 'Lớp truyền tải',
      protocolAdapter: 'Bộ chuyển đổi giao thức',
      targetFirmware: 'Firmware đích',
      watchdogState: 'Trạng thái Watchdog',
      framesCounter: 'Gói tin Gửi / Nhận / Lỗi',
      lastAck: 'ACK gần nhất / Độ trễ',
      none: 'Chưa có',
      faultSimTitle: 'Mô phỏng sự cố (Mock Transport)',
      simLinkDrop: 'Giả lập mất kết nối',
      injectProtoErr: 'Tạo lỗi giao thức',
      benchTestTitle: 'Kiểm tra nhóm động cơ',
      benchTestDesc:
        'L298N điều khiển 2 kênh cầu H (nhóm Trái & nhóm Phải). Nhấn để phát xung nhẹ (+75) trong 450 ms rồi tự động STOP.',
      safetyInterlockLabel: 'Khóa an toàn:',
      safetyInterlockText:
        'Xác nhận đã kê cao khung xe, 4 bánh không chạm sàn và đã kiểm tra dây nguồn.',
      pulseLeft: 'Thử nhóm Trái',
      pulsingLeft: 'Đang chạy Trái...',
      pulseRight: 'Thử nhóm Phải',
      pulsingRight: 'Đang chạy Phải...',
      protocolBoundaryNote:
        'Chân Arduino và mã lệnh chính thức được tách riêng khỏi ứng dụng để đồng bộ theo đặc tả firmware chung.',
      eventLogTitle: 'Nhật ký sự kiện',
      eventLogDesc:
        'Theo dõi trạng thái Bluetooth, lệnh lái, dừng khẩn cấp và lỗi giao thức',
      filterAll: 'Tất cả',
      filterLink: 'Kết nối',
      filterDrive: 'Lệnh lái',
      filterSafety: 'An toàn',
      filterErrors: 'Lỗi',
      clear: 'Xóa nhật ký',
      emptyLogs: 'Không có sự kiện nào phù hợp với bộ lọc.',
    },
    settings: {
      title: 'Cài đặt lái & Cân bằng',
      languageLabel: 'Ngôn ngữ giao diện',
      languageVi: 'Tiếng Việt',
      languageEn: 'English',
      defaultInterface: 'Chế độ điều khiển mặc định',
      trimLabel: 'Cân chỉnh lệch Trái / Phải (Trim)',
      trimBalanced: '0 (Cân bằng)',
      trimBiasLeft: 'Lệch Trái',
      trimBiasRight: 'Lệch Phải',
      trimLeftEnd: 'Giảm Trái (-30%)',
      trimRightEnd: 'Giảm Phải (+30%)',
      centerTrim: 'Đưa về 0',
      trimDesc:
        'Điều chỉnh cân bằng PWM giữa hai bên bánh để xe đi thẳng hơn.',
      profileCeilingsTitle: 'Giới hạn tốc độ theo chế độ',
      profileCeilingsDesc:
        'Đặt mức công suất PWM tối đa cho từng chế độ lái.',
      profilePrecisionDesc:
        'Tốc độ chậm chính xác để căn chỉnh và đi trong không gian hẹp',
      profileNormalDesc:
        'Tốc độ cân bằng ổn định khi chạy trong nhà',
      profileSportDesc:
        'Công suất tối đa cho đường chạy rộng thoáng',
      activeTag: '(Đang chọn)',
      rememberDevice: 'Ghi nhớ thiết bị HC-05 đã ghép gần nhất',
      safetyInvariant:
        'Quy tắc an toàn: Kết nối lại không bao giờ tự chạy tiếp lệnh cũ.',
      resetPrefs: 'Khôi phục mặc định',
      devCredit: 'Phát triển bởi KorlenDev · v1.0',
    },
    statusLabels: {
      profile: 'Chế độ',
      watchdog: 'Watchdog',
      trim: 'Trim',
      centered: 'Cân bằng (0)',
    },
  },
  en: {
    nav: {
      control: 'Control',
      diagnostics: 'Diagnostics',
      settings: 'Settings',
    },
    bt: {
      connectBtn: 'Connect BT',
      connecting: 'Connecting...',
      notConnected: 'Not Connected',
      localPreview: 'Local Preview Only',
      rfcommReady: 'RFCOMM SPP Ready',
      stopLatched: 'STOP Latched',
      manageLink: 'Manage Link',
      selectDevice: 'Select HC-05',
      modalTitle: 'Bluetooth Classic (SPP)',
      modalSubtitleMock:
        'Simulated HC-05 RFCOMM transport active for prototype testing',
      modalSubtitleReal: 'Select a paired HC-05 serial module',
      connect: 'Connect',
      disconnect: 'Disconnect',
      pairing: 'Pairing...',
      safetyRule:
        'Safety rule: Connecting or reconnecting always initializes motors to STOP (L: 0, R: 0).',
      ledDisconnected: 'No BT',
      ledConnected: 'BT On',
    },
    controls: {
      splitPads: 'Split Pads',
      splitSticks: 'Split Sticks',
      throttleTitle: 'Throttle',
      throttleSub: 'Forward / Reverse',
      steeringTitle: 'Steering',
      steeringSub: 'Turn Left / Right',
      forward: 'FORWARD',
      reverse: 'REVERSE',
      left: 'LEFT',
      right: 'RIGHT',
      keysThrottle: 'Keys: W / S or ↑ / ↓',
      keysSteering: 'Keys: A / D or ← / →',
      emergencyStop: 'EMERGENCY STOP',
      channelSetpoints: 'Road Sim & Drive Channels',
      leftGroup: 'Left Group',
      rightGroup: 'Right Group',
      motorSpeed: 'Motor Speed',
      profilePrecision: 'Slow',
      profileNormal: 'Normal',
      profileSport: 'Fast',
      profileMax: 'Max',
      speedometerTitle: 'Speedometer',
      gearboxTitle: 'Gearbox',
      shiftUp: 'Shift Up',
      shiftDown: 'Shift Down',
      gearPrefix: 'Gear',
      limitLabel: 'Limit',
      roadStandby: 'STANDBY',
      roadForward: 'DRIVING FORWARD',
      roadReverse: 'REVERSING',
      roadTurnLeft: 'TURNING LEFT',
      roadTurnRight: 'TURNING RIGHT',
      roadStopped: 'STOP LATCHED',
    },
    diagnostics: {
      title: 'Link Diagnostics',
      sendHeartbeat: 'Send Heartbeat',
      transport: 'Transport',
      protocolAdapter: 'Protocol Adapter',
      targetFirmware: 'Target Firmware',
      watchdogState: 'Watchdog State',
      framesCounter: 'Frames TX / RX / ERR',
      lastAck: 'Last ACK / RTT',
      none: 'None',
      faultSimTitle: 'Mock Transport Fault Simulation',
      simLinkDrop: 'Simulate Link Drop',
      injectProtoErr: 'Inject Protocol Error',
      benchTestTitle: 'Motor Group Bench Test',
      benchTestDesc:
        'L298N provides two dual H-bridge channels (Left group & Right group). Test pulses send low setpoint (+75) for 450 ms then auto-STOP.',
      safetyInterlockLabel: 'Safety Interlock:',
      safetyInterlockText:
        'Confirm robot chassis is elevated with all four wheels clear of the floor and wiring verified.',
      pulseLeft: 'Pulse Left Group',
      pulsingLeft: 'Pulsing Left...',
      pulseRight: 'Pulse Right Group',
      pulsingRight: 'Pulsing Right...',
      protocolBoundaryNote:
        'Arduino pin assignments and final command codes are intentionally decoupled from this app and defined in the shared firmware spec.',
      eventLogTitle: 'Event Log',
      eventLogDesc:
        'Live Bluetooth link, drive commands, safety stops, and protocol events',
      filterAll: 'All',
      filterLink: 'Link',
      filterDrive: 'Drive',
      filterSafety: 'Safety',
      filterErrors: 'Errors',
      clear: 'Clear',
      emptyLogs: 'No log events match the selected filter.',
    },
    settings: {
      title: 'Drive & Trim Settings',
      languageLabel: 'Interface Language',
      languageVi: 'Tiếng Việt',
      languageEn: 'English',
      defaultInterface: 'Default Control Interface',
      trimLabel: 'Left / Right Software Trim',
      trimBalanced: '0 (Balanced)',
      trimBiasLeft: 'Bias Left',
      trimBiasRight: 'Bias Right',
      trimLeftEnd: 'Trim Left (-30%)',
      trimRightEnd: 'Trim Right (+30%)',
      centerTrim: 'Center Trim',
      trimDesc:
        'Adjusts software PWM balance between Left and Right motor groups to compensate for mechanical drift.',
      profileCeilingsTitle: 'Profile Speed Ceilings',
      profileCeilingsDesc:
        'Configure maximum PWM percentage allowed per driving profile.',
      profilePrecisionDesc:
        'Low-speed bench calibration & tight maneuvering cap',
      profileNormalDesc:
        'Balanced indoor floor speed & predictable steering',
      profileSportDesc: 'Full output ceiling for open-floor runs',
      activeTag: '(Active)',
      rememberDevice: 'Remember last paired HC-05 device preference',
      safetyInvariant:
        'Safety invariant: Reconnecting never auto-resumes prior motor commands.',
      resetPrefs: 'Reset Preferences',
      devCredit: 'Dev by KorlenDev · v1.0',
    },
    statusLabels: {
      profile: 'Profile',
      watchdog: 'Watchdog',
      trim: 'Trim',
      centered: 'Centered (0)',
    },
  },
};
