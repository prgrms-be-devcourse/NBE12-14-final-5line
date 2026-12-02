export type Slope = {
  name: string;
  difficulty?: string;
  length?: number;
  gradient?: number | string;
  openDay?: boolean;
  openNight?: boolean;
};

type ResortGuide = {
  domain: string;
  map?: string;
  mapImage?: string;
  mapLayers?: string[];
  priceGuide?: string;
  firstPriceDate?: string;
  openingOffer?: { date: string; url: string };
  source: string;
  slopes: Slope[];
  total?: number;
  statusDate?: string;
  namesWithoutHomepage?: string[];
};

type SlopeSpec = [name: string, difficulty: string, length?: number, gradient?: number | string];

function courses(specs: SlopeSpec[]): Slope[] {
  return specs.map(([name, difficulty, length, gradient]) => ({ name, difficulty, length, gradient }));
}

const resortGuides: ResortGuide[] = [
  {
    statusDate: undefined,
    map: 'https://m.konjiamresort.co.kr/ski/skiLift.dev',
    mapImage: 'https://m.konjiamresort.co.kr/common/images/ski/img-slope3.jpg',
    domain: 'konjiamresort.co.kr', source: 'https://m.konjiamresort.co.kr/ski/skiLift.dev',
    slopes: [
      { name: '그램', difficulty: '초급', length: 497, gradient: 12.3 },
      { name: '익시오', difficulty: '초·중급', length: 757, gradient: 18.3 },
      { name: '씽큐 1', difficulty: '상급', length: 548, gradient: 31.2 },
      { name: '씽큐 2', difficulty: '중급', length: 828, gradient: 24.2 },
      { name: '홈봇 1/2', difficulty: '중·상급', length: 380, gradient: 25.3 },
      { name: '홈봇 3', difficulty: '초·중급', length: 1049, gradient: 22.5 },
      { name: '홈봇 4', difficulty: '중급', length: 462, gradient: 25.3 },
      { name: 'CNP 1', difficulty: '초·중급', length: 204, gradient: 11.3 },
      { name: 'CNP 2', difficulty: '상급', length: 1087, gradient: 25 },
    ] satisfies Slope[],
  },
  {
    statusDate: '2026-12-02',
    map: 'https://www.yongpyong.co.kr/kor/skiNboard/slope/slopeMap.do',
    mapImage: 'https://www.yongpyong.co.kr/images/kor/skiNboard/img_slope01.png',
    domain: 'yongpyong.co.kr', source: 'https://www.yongpyong.co.kr/kor/skiNboard/slope/openStatusBoard.do',
    slopes: [
      { name: '옐로우', difficulty: '초급', openDay: true },
      { name: '뉴옐로우', difficulty: '초급', openDay: false },
      { name: '메가그린', difficulty: '초·중급', openDay: false },
      { name: '핑크', difficulty: '초·중급', openDay: true },
      { name: '골드파라다이스', difficulty: '중급', openDay: false },
      { name: '레인보우파라다이스', difficulty: '중급', openDay: false },
      { name: '레드파라다이스', difficulty: '중급', openDay: false },
      { name: '레드골드브릿지', difficulty: '중급', openDay: false },
      { name: '실버파라다이스', difficulty: '중급', openDay: false },
      { name: '골드환타스틱', difficulty: '중·상급', openDay: false },
      { name: '블루', difficulty: '상급', openDay: false },
      { name: '골드밸리', difficulty: '상급', openDay: false },
      { name: '레인보우4', difficulty: '상급', openDay: false },
      { name: '뉴레드', difficulty: '상급', openDay: true },
      { name: '뉴골드', difficulty: '최상급', openDay: false },
      { name: '레인보우1', difficulty: '최상급', openDay: false },
      { name: '레인보우2', difficulty: '최상급', openDay: false },
      { name: '레인보우3', difficulty: '최상급', openDay: false },
      { name: '레드', difficulty: '최상급', openDay: true },
      { name: '실버', difficulty: '최상급', openDay: false },
      { name: '드래곤파크', difficulty: '익스트림', openDay: false },
    ] satisfies Slope[],
  },
  {
    domain: 'mdysresort.com',
    map: 'https://www.mdysresort.com/ski/slope.asp',
    mapImage: 'https://www.mdysresort.com/images/contents/ski/map.jpg',
    source: 'https://www.mdysresort.com/ski/slope_lift.asp',
    slopes: courses([
      ['서역기행', '초급', 3413, 13.7], ['이스턴', '초급', 374, 17.9],
      ['루키힐', '중급', 721, 21.3], ['웨스턴', '중급', 305, 16.7],
      ['터보', '중급', 1430, 18.8], ['썬다운', '중급', 577, 27.6],
      ['프리웨이', '상급', 879, 23.1], ['파노라마', '상급', 737, 24.7],
      ['레이더스 하단', '상급', 473, 30.7], ['야마가', '상급', 1039, 26.4],
      ['레이더스 상단', '최상급', 480, 39], ['스피츠 하단', '초급', 720, 17.7],
      ['실크로드 하단', '중급', 1714, 17.9], ['실크로드 상단', '중급', 4386, 14.6],
      ['커넥션', '중급', 1078, 20.9], ['미뉴에트', '상급', 1339, 30.6],
      ['모차르트', '최상급', 520, 39.2], ['알레그로', '최상급', 467, 38],
      ['왈츠', '최상급', 111, 12.7], ['카덴자', '최상급', 252, 29.4], ['폴카', '최상급', 428, 38.3],
    ]),
  },
  {
    domain: 'sonohotelsresorts.com',
    map: 'https://www.sonohotelsresorts.com/skiboard/aboutus',
    mapImage: '/ski-maps/vivaldi.svg',
    priceGuide: 'https://www.sonohotelsresorts.com/reserve/newAndHot/dtl?salesNo=294441',
    firstPriceDate: '2026-12-19',
    source: 'https://www.sonohotelsresorts.com/skiboard/aboutus',
    total: 10,
    slopes: courses([
      ['발라드', '초급', 508, '8°'], ['레게', '중상급', 570, '14°'],
      ['클래식', '중상급', 450, '12°'], ['펑키', '중상급', 575, '16°'],
      ['테크노Ⅰ', '중상급', 480, '11°'], ['테크노Ⅱ', '상급', 680, '17°'],
      ['힙합Ⅰ', '중상급', 240, '11°'], ['힙합Ⅱ', '중상급', 620, '15°'],
      ['블루스', '초심', 365, '4°'], ['재즈', '중급', 900, '12°'],
    ]),
  },
  {
    domain: 'alpensia.com',
    namesWithoutHomepage: ['알펜시아 스키700', '알펜시아리조트 스키장'],
    map: 'https://www.alpensia.com/ski/introduction-slope.do',
    mapImage: 'https://www.alpensia.com/images/ski/place_slope.jpg',
    source: 'https://www.alpensia.com/ski/slope-now.do',
    total: 6,
    slopes: courses([
      ['알파', '초급', 648, 6.9], ['브라보', '중급', 1351, 8.6],
      ['찰리', '최상급', 374, 21.1], ['델타', '상급', 634, 16.5],
      ['에코', '상급', 762, 15.9], ['폭스트롯', '최상급', 826, 14.4],
    ]),
  },
  {
    domain: 'edenvalley.co.kr',
    map: 'https://www.edenvalley.co.kr/Ski/View.asp?location=01-1',
    mapImage: 'https://www.edenvalley.co.kr/images/Ski/slope_img_181212.jpg',
    source: 'https://www.edenvalley.co.kr/Ski/01-1.asp',
    slopes: courses([
      ['베이직', '초급', 587, 12], ['메인', '초급', 454, 10],
      ['쥬피터', '중급', 1023, 17], ['우라누스', '중급', 1495, 16],
      ['머큐리', '상급', 949, 27], ['비너스', '상급', 862, 30],
    ]),
  },
  {
    domain: 'elysian.co.kr',
    map: 'https://www.elysian.co.kr/about-gangchon/ski?backpath=homeg',
    mapImage: 'https://www.elysian.co.kr/assets/slopemap11-179c2ac6.webp',
    source: 'https://www.elysian.co.kr/about-gangchon/ski?backpath=homeg',
    total: 10,
    slopes: courses([
      ['팬더', '초급'], ['래빗', '초급'], ['드래곤', '중급'], ['퓨마', '중급'],
      ['호스', '중급'], ['디어', '중급'], ['페가수스', '중급'], ['제브라', '중급'],
      ['재규어', '최상급'], ['레퍼드', '최상급'],
    ]),
  },
  {
    domain: 'oakvalley.co.kr',
    map: 'https://oakvalley.co.kr/ski/introduction/slope',
    mapImage: '/ski-maps/oak.svg',
    priceGuide: 'https://reservation.oakvalley.co.kr/ski/guest/Guest.jsp',
    source: 'https://oakvalley.co.kr/ski/introduction/slope',
    total: 3,
    slopes: courses([['I', '초급', 620, 8], ['F', '중급', 448, 22], ['G', '중급', 725, 20]]),
  },
  {
    domain: 'o2resort.com',
    map: 'https://www.o2resort.com/SKI/slope.jsp',
    mapImage: 'https://www.o2resort.com/common/images/ski/slope_img02.jpg',
    source: 'https://www.o2resort.com/SKI/slopeOpen.jsp',
    total: 12,
    slopes: courses([
      ['드림1', '초급', 556, 9], ['드림2', '초급', 963, 12],
      ['헤드', '중급', 1155, 15], ['해피', '중급', 2144, 18],
      ['글로리1', '상급', 561, 31], ['글로리2', '상급', 628, 27], ['글로리3', '상급', 3256, 19],
      ['패션1', '최상급', 1057, 36], ['패션2', '최상급', 735, 32],
      ['첼린지1', '최상급', 582, 32], ['첼린지2', '최상급', 807, 41], ['첼린지3', '최상급', 753, 40],
    ]),
  },
  {
    domain: 'wellihillipark.com',
    map: 'https://mapi.wellihillipark.com/webpage/ski/ski02.asp',
    mapImage: '/ski-maps/welli.svg',
    priceGuide: 'https://www.wellihillipark.com/snowpark',
    openingOffer: { date: '2026-12-04', url: 'https://www.wellihillipark.com/home/customer/notice/detail?seq=926' },
    source: 'https://mapi.wellihillipark.com/webpage/ski/ski02.asp',
    total: 20,
    slopes: courses([
      ['알파 A1', '중급', 450], ['알파 A2', '초급', 598], ['알파 A3', '초급', 539],
      ['브라보 B1', '중급', 1112], ['브라보 B2', '중급', 1038],
      ['챌린지 C1', '상급', 370], ['챌린지 C2', '상급', 275], ['챌린지 C3', '최상급', 504],
      ['챌린지 C4', '상급', 827], ['챌린지 C5', '상급', 661],
      ['델타 D1', '초급', 620], ['슈퍼파이프 D2', '상급', 420],
      ['웨이브 D+', '중급', 1000], ['모글 D+', '최상급', 240],
      ['에코 E1', '최상급', 625], ['에코 E2', '상급', 650], ['에코 E3', '최상급', 351],
      ['스타 익스프레스 S1', '중급', 1786], ['스타 익스프레스 S2', '초급', 814],
    ]),
  },
  {
    domain: 'jisanresort.co.kr',
    map: 'https://jisanresort.co.kr/w/ski/slopes/info.asp',
    mapImage: 'https://jisanresort.co.kr/w/asset/images/sub/ski/slopes_map.jpg',
    source: 'https://jisanresort.co.kr/w/ski/slopes/info.asp',
    slopes: courses([
      ['1-1', '초급'], ['1', '초급'], ['2', '중급'], ['뉴 오렌지', '중급'],
      ['3 (어린이 전용)', '중급'], ['5', '상급'], ['6', '최상급'], ['7', '중상급'],
    ]),
  },
  {
    domain: 'high1.com',
    map: 'https://www.high1.com/ski/slopeView.do?key=748&mode=p',
    mapImage: 'https://www.high1.com/site/ski/images/contents/ski_map.jpg',
    source: 'https://www.high1.com/ski/slopeView.do?key=748&mode=p',
    slopes: courses([
      ['제우스Ⅰ', '초급', 2328, '9.48°'], ['제우스Ⅱ', '초급', 2198, '7.49°'],
      ['제우스Ⅲ', '초급', 1835, '8.73°'], ['제우스Ⅲ-1', '초급', 1023, '6.8°'],
      ['빅토리아Ⅰ', '상급', 1439, '15.58°'], ['빅토리아Ⅱ', '상급', 1382, '18.72°'],
      ['빅토리아Ⅲ', '최상급', 1311, '17.01°'], ['헤라Ⅰ', '중급', 1508, '14.86°'],
      ['헤라Ⅱ', '중상급', 1301, '17.40°'], ['헤라Ⅲ', '상급', 1278, '19.75°'],
      ['아폴로Ⅰ', '상급', 1506, '11.35°'], ['아폴로Ⅱ', '상급', 863, '20.32°'],
      ['아폴로Ⅲ', '상급', 754, '15.85°'], ['아폴로Ⅳ', '상급', 1569, '15.45°'],
      ['아폴로Ⅴ', '최상급', 1239, '22.13°'], ['아폴로Ⅵ', '상급', 1543, '18.03°'],
      ['아테나Ⅱ', '중급', 1666, '10.7°'], ['아테나Ⅲ', '초급', 1862, '7.28°'],
      ['아테나Ⅲ-1', '초급', 1162, '6.8°'],
    ]),
  },
  {
    domain: 'phoenixhnr.co.kr',
    map: 'https://phoenixhnr.co.kr/static/pyeongchang/snowpark/slope-lift?tabId=2',
    mapImage: 'https://phoenixhnr.co.kr/images/ko/snowpark/bg-slope-map.jpg',
    mapLayers: [
      'slope-beginning.png', 'slope-intermediate.png', 'upper-Intermediate.png',
      'slope-superlative.png', 'slope-expert.png', 'slope-park.png',
    ].map(name => `https://phoenixhnr.co.kr/images/ko/snowpark/${name}`),
    source: 'https://phoenixhnr.co.kr/static/pyeongchang/snowpark/slope-lift?tabId=2',
    statusDate: '2026-12-02',
    slopes: courses([
      ['스패로우', '초급', 978, "6° 59′"], ['펭귄', '초급', 665, "8° 20′"],
      ['도도 (강습 전용)', '초급', 350, "6° 41′"], ['키위', '중급', 550, "13° 00′"],
      ['파노라마', '중급', 1450, "9° 58′"], ['호크', '중급', 643, "11° 17′"],
      ['밸리', '중상급', 1110], ['듀크', '중상급', 818, "13° 45′"],
      ['슬로프스타일', '중상급', 602, "14° 56′"], ['챔피온', '상급', 960, "16° 05′"],
      ['환타지', '상급', 503, "10° 05′"], ['디지', '최상급', 866, "15° 24′"],
      ['모글', '최상급', 319, "19° 00′"], ['파라다이스', '최상급', 912, "15° 39′"],
      ['익스트림 파크 (킥커 존)', '파크', 765, "9° 21′"], ['익스트림 파크 (파크 존)', '파크', 765, "9° 21′"],
      ['하프파이프', '파크', 168, "16° 44′"],
    ]).map(slope => ({ ...slope, openDay: ['스패로우', '도도 (강습 전용)', '호크'].includes(slope.name), openNight: false })),
  },
];

export function findResortGuide(homepage: string | null, name: string | null) {
  const host = homepage ? new URL(homepage).hostname : '';
  return resortGuides.find(resort =>
    host === resort.domain || host.endsWith(`.${resort.domain}`) ||
    (!host && name != null && resort.namesWithoutHomepage?.includes(name)),
  );
}
