<template>
  <div class="app-container home-page">
    <div class="home-hero">
      <div class="home-hero__content">
        <h1 class="home-hero__title">{{ $t('home.hero.welcomeTitle', { greeting: heroGreeting }) }}</h1>
        <p class="home-hero__subtitle">{{ $t('home.hero.subtitle') }}</p>
      </div>
      <div class="home-hero__meta">
        <div class="home-hero__clock">{{ heroTime }}</div>
        <div class="home-hero__date">{{ heroDate }}</div>
      </div>
    </div>

    <div class="home-overview">
      <div class="home-overview__body">
        <div class="home-overview__flowchart">
          <div class="home-section-title">
            <div class="home-section-title__marker"></div>
            <span>{{ $t('home.overview.panorama') }}</span>
          </div>
          <div class="home-overview__flowchart-shell">
            <div class="flowchart">
              <div class="flowchart__stage flowchart__stage--scene">
                <span class="flowchart__stage-title">{{ $t('home.flowchart.realScene') }}</span>
                <div class="flowchart__body">
                  <div class="flowchart__scene-gallery">
                    <div
                      v-for="item in sceneImages"
                      :key="item.key"
                      class="flowchart__scene-card"
                      :class="`flowchart__scene-card--${item.key}`"
                    >
                      <img :src="item.src" :alt="item.alt" loading="lazy" />
                    </div>
                  </div>
                </div>
              </div>
              <div class="flowchart__connector">
                <div class="flowchart__lane">
                  <div class="flowchart__lane-label flowchart__lane-label--green">{{ $t('home.flowchart.bindDevice') }}</div>
                  <div class="flowchart__lane-arrow">
                    <div class="flow-arrow flow-arrow--green">
                      <div class="flow-arrow__line"></div>
                      <div class="flow-arrow__head"></div>
                    </div>
                  </div>
                </div>
              </div>
              <div class="flowchart__stage flowchart__stage--device">
                <div class="flow-arrow flow-arrow--vertical flow-arrow--dark-blue flow-arrow--device-top">
                  <div class="flow-arrow__line"></div>
                  <div class="flow-arrow__head"></div>
                </div>
                <div class="flow-arrow flow-arrow--vertical flow-arrow--dark-blue flow-arrow--device-bottom">
                  <div class="flow-arrow__line"></div>
                  <div class="flow-arrow__head"></div>
                </div>
                <span class="flowchart__stage-title">{{ $t('home.flowchart.deviceMgmt') }}</span>
                <div class="flowchart__body">
                  <div class="flowchart__row">
                    <div class="flowchart__cell">
                      <svg class="icon" viewBox="0 0 1024 1024" width="46%" height="30%" style="position: absolute; left: 50%; top: 30%;">
                        <path d="M646.736842 161.684211a215.578947 215.578947 0 0 0-215.578947 215.578947 53.894737 53.894737 0 0 0 107.789473 0 107.789474 107.789474 0 0 1 215.578948 0 53.894737 53.894737 0 0 0 107.789473 0 215.578947 215.578947 0 0 0-215.578947-215.578947z" fill="#13227a"></path>
                        <path d="M646.736842 0a377.263158 377.263158 0 0 0-377.263158 377.263158 53.894737 53.894737 0 0 0 107.789474 0 269.473684 269.473684 0 0 1 538.947368 0 53.894737 53.894737 0 0 0 107.789474 0 377.263158 377.263158 0 0 0-377.263158-377.263158z" fill="#13227a"></path>
                        <path d="M862.315789 592.842105h-161.68421V377.263158a53.894737 53.894737 0 0 0-107.789474 0v215.578947H107.789474a107.789474 107.789474 0 0 0-107.789474 107.789474v215.578947a107.789474 107.789474 0 0 0 107.789474 107.789474h754.526315a107.789474 107.789474 0 0 0 107.789474-107.789474v-215.578947a107.789474 107.789474 0 0 0-107.789474-107.789474zM195.637895 850.458947a53.894737 53.894737 0 1 1 8.08421-75.991579 53.894737 53.894737 0 0 1-8.08421 75.991579zM377.263158 862.315789a53.894737 53.894737 0 1 1 53.894737-53.894736 53.894737 53.894737 0 0 1-53.894737 53.894736z" fill="#13227a"></path>
                      </svg>
                      <div class="flowchart__tag flowchart__tag--blue flowchart__tag--cell">{{ $t('home.flowchart.device') }}</div>
                    </div>
                    <div class="flowchart__cell">
                      <div class="flowchart__caption flowchart__caption--template">{{ $t('home.flowchart.linkTemplate') }}</div>
                      <div class="flow-arrow flow-arrow--dark-blue flow-arrow--template">
                        <div class="flow-arrow__line"></div>
                        <div class="flow-arrow__head"></div>
                      </div>
                      <div class="flowchart__spacer"></div>
                    </div>
                    <div class="flowchart__cell">
                      <svg class="icon" viewBox="0 0 1024 1024" width="48%" height="30%" style="position: absolute; left: 8%; top: 32%;">
                        <path d="M894.176 670.4l31.072 14.912c30.944 14.912 42.24 48.96 25.248 76.032-6.176 9.6-14.912 17.248-25.248 22.08l-361.824 174.08a120.16 120.16 0 0 1-102.848 0l-361.792-174.08c-30.976-14.88-42.304-48.96-25.28-76.032 6.176-9.6 14.944-17.216 25.248-22.08l31.04-14.944 330.784 159.104a120.32 120.32 0 0 0 97.44 2.432l5.408-2.432 330.752-159.104z" fill="#13227a"></path>
                        <path d="M894.176 457.056l31.072 14.912c30.944 14.912 42.24 48.96 25.248 76.032-6.176 9.6-14.912 17.28-25.248 22.08l-361.824 174.08a120.16 120.16 0 0 1-102.848 0l-361.792-174.08c-30.976-14.88-42.304-48.928-25.28-76.032 6.176-9.568 14.944-17.216 25.248-22.048l31.04-14.944 330.784 159.104a120.32 120.32 0 0 0 97.44 2.432l5.408-2.432 330.752-159.104z" fill="#13227a"></path>
                        <path d="M563.424 84.576l361.792 174.08c30.976 14.912 42.304 48.96 25.28 76.032-6.176 9.6-14.912 17.216-25.248 22.08l-361.824 174.08a120.16 120.16 0 0 1-102.848 0l-361.792-174.08c-30.976-14.912-42.304-48.96-25.28-76.032 6.176-9.6 14.944-17.248 25.248-22.08l361.824-174.08a120.16 120.16 0 0 1 102.848 0z" fill="#13227a"></path>
                      </svg>
                      <div class="flowchart__tag flowchart__tag--blue flowchart__tag--cell">{{ $t('home.flowchart.varTemplate') }}</div>
                    </div>
                  </div>
                  <div class="flowchart__row">
                    <div style="position: absolute; left: 40%; top: 20%;">
                      <svg class="icon" viewBox="0 0 1024 1024" width="37%" height="37%"><path d="M218.5 740.2h128.3c8.9 0 16.1-7.2 16.1-16.1V319.5c0-8.9-7.2-16.1-16.1-16.1H218.5c-8.9 0-16.1 7.2-16.1 16.1v404.6c0 8.9 7.2 16.1 16.1 16.1zM449.8 740.2h128.3c8.9 0 16.1-7.2 16.1-16.1V155.7c0-8.9-7.2-16.1-16.1-16.1H449.8c-8.9 0-16.1 7.2-16.1 16.1v568.4c-0.1 8.9 7.2 16.1 16.1 16.1zM681 740.2h128.3c8.9 0 16.1-7.2 16.1-16.1V483.3c0-8.9-7.2-16.1-16.1-16.1H681c-8.9 0-16.1 7.2-16.1 16.1v240.8c0 8.9 7.2 16.1 16.1 16.1zM846.9 810.8h-674c-8.9 0-16.1 7.2-16.1 16.1v38.4c0 8.9 7.2 16.1 16.1 16.1h673.9c8.9 0 16.1-7.2 16.1-16.1V827c0.1-8.9-7.1-16.2-16-16.2z" fill="#13227a"></path></svg>
                    </div>
                    <div class="flowchart__tag flowchart__tag--blue flowchart__tag--center" style="top: 60%;">{{ $t('home.flowchart.receiveData') }}</div>
                  </div>
                  <div class="flowchart__row">
                    <div style="position: absolute; left: 42%; top: 22%;">
                      <svg class="icon" viewBox="0 0 1024 1024" version="1.1" xmlns="http://www.w3.org/2000/svg" width="33%" height="33%"><path fill="#13227a" d="M929.408 488.277333l-2.816-4.266666a238.464 238.464 0 0 0-62.848-63.146667l-3.242667-2.218667v-3.797333a252.416 252.416 0 0 0-19.541333-82.090667 260.266667 260.266667 0 0 0-59.264-85.12 266.410667 266.410667 0 0 0-87.381333-57.728 278.058667 278.058667 0 0 0-253.184 25.898667 270.549333 270.549333 0 0 0-64.768 60.330667l-3.328 4.266666-5.290667-1.365333a169.088 169.088 0 0 0-41.685333-5.248 160.554667 160.554667 0 0 0-114.218667 46.293333 155.648 155.648 0 0 0-35.925333 51.925334l-2.56 6.229333v0.554667a163.328 163.328 0 0 0-8.832 73.429333l0.554666 5.12-4.48 2.645333a210.304 210.304 0 0 0-54.912 47.658667 209.92 209.92 0 0 0-32.298666 215.424 209.066667 209.066667 0 0 0 47.445333 68.266667 213.717333 213.717333 0 0 0 149.76 62.037333h453.632a248.746667 248.746667 0 0 0 92.928-17.493333 240.512 240.512 0 0 0 78.122667-51.541334 235.306667 235.306667 0 0 0 53.845333-77.44 235.349333 235.349333 0 0 0-19.712-218.581333z m-180.608 32.853334a31.658667 31.658667 0 0 1-21.930667 8.533333 32.042667 32.042667 0 0 1-23.296-10.026667l-67.84-72.021333v245.205333a32 32 0 0 1-64 0v-245.205333l-67.84 72.021333a32 32 0 0 1-46.592-43.904l123.178667-130.645333a31.914667 31.914667 0 0 1 46.549333 0l123.136 130.645333a31.957333 31.957333 0 0 1-1.365333 45.397334z"></path></svg>
                    </div>
                    <div class="flowchart__tag flowchart__tag--blue flowchart__tag--center" style="top: 60%;">{{ $t('home.flowchart.dataCloud') }}</div>
                  </div>
                </div>
              </div>
              <div class="flowchart__connector">
                <div class="flowchart__lane">
                  <div class="flowchart__lane-label flowchart__lane-label--blue">{{ $t('home.flowchart.dataCloud') }}</div>
                  <div class="flowchart__lane-arrow">
                    <div class="flow-arrow flow-arrow--blue">
                      <div class="flow-arrow__line"></div>
                      <div class="flow-arrow__head"></div>
                    </div>
                  </div>
                </div>
              </div>
              <div class="flowchart__stage flowchart__stage--integration">
                <span class="flowchart__stage-title">{{ $t('home.flowchart.dataIntegration') }}</span>
                <div class="flowchart__body">
                  <div class="flowchart__row">
                    <div style="position: absolute; left: 40%; top: 24%;">
                      <svg class="icon" viewBox="0 0 1024 1024" width="33%" height="25%"><path d="M896 405.333333v128c0 106.026667-171.946667 192-384 192s-384-85.973333-384-192v-128c0 106.026667 171.946667 192 384 192s384-85.973333 384-192z m-768 213.333334c0 106.026667 171.946667 192 384 192s384-85.973333 384-192v128c0 106.026667-171.946667 192-384 192s-384-85.973333-384-192v-128z m384-106.666667c-212.053333 0-384-85.973333-384-192S299.946667 128 512 128s384 85.973333 384 192-171.946667 192-384 192z" fill="#fc00a4"></path></svg>
                    </div>
                    <div class="flowchart__tag flowchart__tag--pink flowchart__tag--center" style="top: 56%;">{{ $t('home.flowchart.realtimeData') }}</div>
                  </div>
                  <div class="flowchart__row">
                    <div style="position: absolute; left: 38%; top: 24%;">
                      <svg class="icon" viewBox="0 0 1024 1024" width="38%" height="30%"><path d="M725.333333 682.666667v-42.666667a21.333333 21.333333 0 0 0-42.666666 0v64a21.333333 21.333333 0 0 0 21.333333 21.333333h64a21.333333 21.333333 0 0 0 0-42.666666h-42.666667z m-142.570666 148.906666H256a42.666667 42.666667 0 0 1-42.666667-42.666666V234.666667a42.666667 42.666667 0 0 1 42.666667-42.666667h511.573333a42.666667 42.666667 0 0 1 42.666667 42.666667v288.064A192 192 0 0 0 582.762667 831.573333zM341.248 341.205333a21.333333 21.333333 0 1 0 0 42.645334h255.829333a21.333333 21.333333 0 1 0 0-42.645334H341.248z m0 127.914667a21.333333 21.333333 0 1 0 0 42.645333h170.538667a21.333333 21.333333 0 1 0 0-42.645333h-170.538667zM704 832a149.333333 149.333333 0 1 1 0-298.666667 149.333333 149.333333 0 0 1 0 298.666667z" fill="#fc00a4"></path></svg>
                    </div>
                    <div class="flowchart__tag flowchart__tag--pink flowchart__tag--center" style="top: 56%;">{{ $t('home.flowchart.historyData') }}</div>
                  </div>
                </div>
              </div>
              <div class="flowchart__connector">
                <div class="flowchart__lane">
                  <div class="flowchart__lane-label flowchart__lane-label--pink">{{ $t('home.flowchart.dataBinding') }}</div>
                  <div class="flowchart__lane-arrow">
                    <div class="flow-arrow flow-arrow--pink">
                      <div class="flow-arrow__line"></div>
                      <div class="flow-arrow__head"></div>
                    </div>
                  </div>
                </div>
              </div>
              <div class="flowchart__stage flowchart__stage--application">
                <span class="flowchart__stage-title">{{ $t('home.flowchart.dataApplication') }}</span>
                <div class="flowchart__body">
                  <div class="flowchart__row">
                    <div class="flowchart__app-panel">
                      <div class="flowchart__caption flowchart__caption--accent">{{ $t('home.flowchart.operateData') }}</div>
                      <svg style="position: absolute; top: 22%; left: 16%;" class="icon" viewBox="0 0 1024 1024" width="19%" height="19%"><path d="M768 64 192 64C121.6 64 64 121.6 64 192l0 576c0 70.4 57.6 128 128 128l576 0c70.4 0 128-57.6 128-128L896 192C896 121.6 838.4 64 768 64zM640 672c0 17.92-14.08 32-32 32l-320 0C270.08 704 256 689.92 256 672l0 0C256 654.08 270.08 640 288 640l320 0C625.92 640 640 654.08 640 672L640 672zM256 480C256 462.08 270.08 448 288 448l256 0C561.92 448 576 462.08 576 480 576 497.92 561.92 512 544 512l-256 0C270.08 512 256 497.92 256 480zM672 320l-384 0C270.08 320 256 305.92 256 288 256 270.08 270.08 256 288 256l384 0C689.92 256 704 270.08 704 288 704 305.92 689.92 320 672 320z" fill="#fc0122"></path></svg>
                      <svg style="position: absolute; top: 44%; left: 14.5%;" class="icon" viewBox="0 0 1024 1024" width="21%" height="21%"><path d="M170.666667 853.333333v-256a341.333333 341.333333 0 1 1 682.666666 0v256h42.666667v85.333334H128v-85.333334h42.666667z m85.333333-256h85.333333a170.666667 170.666667 0 0 1 170.666667-170.666666V341.333333a256 256 0 0 0-256 256z m213.333333-512h85.333334v128h-85.333334V85.333333z m374.528 119.808l60.330667 60.330667-90.453333 90.496-60.373334-60.330667 90.496-90.496zM119.808 265.472l60.330667-60.330667 90.496 90.453334L210.346667 356.010667 119.808 265.472z" fill="#fc0122"></path></svg>
                      <svg style="position: absolute; top: 70%; left: 15.5%;" class="icon" viewBox="0 0 1024 1024" width="19%" height="19%"><path d="M512 64C264.8 64 64 264.8 64 512s200.8 448 448 448 448-200.8 448-448S759.2 64 512 64z m191.2 604L488.8 544H480V256h64v246.4l191.2 110.4-32 55.2z" fill="#fc0122"></path></svg>
                      <div class="flowchart__tag flowchart__tag--accent flowchart__tag--app" style="top: 24%;">{{ $t('home.flowchart.dataReport') }}</div>
                      <div class="flowchart__tag flowchart__tag--accent flowchart__tag--app" style="top: 48%;">{{ $t('home.flowchart.alarmLinkage') }}</div>
                      <div class="flowchart__tag flowchart__tag--accent flowchart__tag--app" style="top: 72%;">{{ $t('home.flowchart.scheduledTask') }}</div>
                    </div>
                  </div>
                  <div class="flowchart__row">
                    <div class="flowchart__app-panel">
                      <div class="flowchart__caption flowchart__caption--accent">{{ $t('home.flowchart.visualization') }}</div>
                      <svg style="position: absolute; top: 30%; left: 15%;" class="icon" viewBox="0 0 1024 1024" width="20%" height="20%"><path d="M238.7968 826.40896c-4.5056 0-9.4208-1.2288-13.5168-3.2768l-90.9312-45.4656a31.1296 31.1296 0 0 1-16.7936-27.4432v-113.8688c0-16.7936 13.9264-30.72 30.72-30.72s30.72 13.9264 30.72 30.72v94.6176l74.1376 36.864c15.1552 7.7824 21.2992 26.2144 13.9264 41.3696-6.144 10.6496-16.7936 17.2032-28.2624 17.2032z" fill="#fc0122" opacity=".4"></path><path d="M512 962.80576a36.0448 36.0448 0 0 1-6.9632-0.8192 27.4432 27.4432 0 0 1-7.3728-2.8672l-90.5216-45.056a31.25248 31.25248 0 0 1-13.9264-41.3696c7.7824-15.1552 26.2144-21.2992 41.3696-13.9264l46.6944 23.3472v-63.8976c0-16.7936 13.9264-30.72 30.72-30.72s30.72 13.9264 30.72 30.72v63.8976l46.6944-23.3472c15.1552-7.3728 33.5872-1.2288 41.3696 13.9264 7.7824 15.1552 1.6384 33.5872-13.9264 41.3696l-90.5216 45.056c-2.4576 1.2288-4.9152 2.048-7.3728 2.8672-2.4576 0.4096-4.5056 0.8192-6.9632 0.8192z" fill="#fc0122"></path><path d="M785.2032 826.40896c-11.0592 0-22.1184-6.144-27.4432-16.7936a30.5152 30.5152 0 0 1 13.9264-41.3696l74.1376-36.864v-94.6176c0-16.7936 13.9264-30.72 30.72-30.72s30.72 13.9264 30.72 30.72v113.8688c0 11.4688-6.5536 22.1184-16.7936 27.4432l-90.9312 45.4656c-5.3248 1.6384-9.8304 2.8672-14.336 2.8672z" fill="#fc0122" opacity=".4"></path><path d="M512 621.60896c-16.7936 0-30.72-13.9264-30.72-30.72v-94.6176l-74.1376-36.864a31.25248 31.25248 0 0 1-13.9264-41.3696c7.7824-15.1552 26.2144-21.2992 41.3696-13.9264l77.4144 38.5024 77.4144-38.5024c15.1552-7.3728 33.5872-1.6384 41.3696 13.9264 7.7824 15.1552 1.6384 33.5872-13.9264 41.3696l-74.1376 36.864v94.6176c0 16.7936-13.9264 30.72-30.72 30.72z" fill="#fc0122"></path><path d="M147.8656 439.33696c-16.7936 0-30.72-13.9264-30.72-30.72V295.15776c0-2.4576 0.4096-4.9152 0.8192-6.9632 0.8192-3.2768 2.048-6.144 3.6864-9.0112 1.2288-2.048 2.4576-3.6864 4.096-5.3248 1.6384-1.6384 3.6864-3.2768 5.7344-4.5056 0.8192-0.4096 2.048-1.2288 2.8672-1.6384l90.5216-45.056c15.1552-7.3728 33.5872-1.6384 41.3696 13.9264 7.7824 15.1552 1.6384 33.5872-13.9264 41.3696l-36.0448 18.0224 36.0448 18.0224c15.1552 7.7824 21.2992 26.2144 13.9264 41.3696a31.1296 31.1296 0 0 1-41.3696 13.9264l-46.6944-23.3472v63.8976c0.4096 15.9744-13.1072 29.4912-30.3104 29.4912z" fill="#fc0122" opacity=".4"></path><path d="M602.9312 189.07136c-4.5056 0-9.4208-1.2288-13.5168-3.2768L512 147.29216l-77.4144 38.5024c-15.1552 7.7824-33.5872 1.6384-41.3696-13.9264a30.5152 30.5152 0 0 1 13.9264-41.3696l90.9312-45.4656c8.6016-4.5056 18.8416-4.5056 27.4432 0l90.9312 45.4656c15.1552 7.7824 21.2992 26.2144 13.9264 41.3696-5.3248 11.0592-15.9744 17.2032-27.4432 17.2032z" fill="#fc0122"></path><path d="M876.1344 439.33696c-16.7936 0-30.72-13.9264-30.72-30.72v-63.8976l-46.6944 23.3472c-15.1552 7.7824-33.5872 1.6384-41.3696-13.9264a30.5152 30.5152 0 0 1 13.9264-41.3696l36.0448-18.0224-36.0448-18.0224a31.25248 31.25248 0 0 1-13.9264-41.3696 31.1296 31.1296 0 0 1 41.3696-13.9264l90.5216 45.056c0.8192 0.4096 2.048 0.8192 2.8672 1.6384 2.4576 1.2288 4.5056 3.2768 6.5536 5.3248l3.6864 4.9152c1.6384 2.8672 2.8672 5.7344 3.6864 9.0112 0.4096 2.4576 0.8192 4.9152 0.8192 6.9632V407.79776c0 18.0224-13.9264 31.5392-30.72 31.5392z" fill="#fc0122" opacity=".4"></path></svg>
                      <svg style="position: absolute; top: 60%; left: 17%;" class="icon" viewBox="0 0 1024 1024" width="16%" height="16%"><path d="M976 16H48a48 48 0 0 0-48 48v720a48 48 0 0 0 48 48h928a48 48 0 0 0 48-48V64a48 48 0 0 0-48-48zM303.12 272.8a8 8 0 0 1 8-8 165.76 165.76 0 0 1 94.4 35.44 8 8 0 0 1 1.04 11.76l-39.44 40a8.8 8.8 0 0 1-11.28 0.88 93.84 93.84 0 0 0-44.32-16 9.12 9.12 0 0 1-8-8.8z m92.16 298.16a169.52 169.52 0 0 1-64.48 26.56h-0.4a153.76 153.76 0 0 1-27.28 2.4 168 168 0 0 1-33.36-332.08 8 8 0 0 1 9.44 8v57.2a8.8 8.8 0 0 1-6.16 8A96 96 0 0 0 303.12 528a93.6 93.6 0 0 0 43.2-10.72 8.8 8.8 0 0 1 10.4 1.36l39.52 40a8 8 0 0 1-0.96 12.32z m34.8-29.84a8 8 0 0 1-11.84 0l-39.04-39.04a9.12 9.12 0 0 1-0.48-11.84A94.8 94.8 0 0 0 384 381.36a9.04 9.04 0 0 1 0.96-11.12l39.6-40a8 8 0 0 1 12 0.64 168 168 0 0 1-6.24 210.08z m190.56 8.56a33.44 33.44 0 1 1-66.88 0V415.44a33.44 33.44 0 1 1 66.88 0z m133.68 0a33.44 33.44 0 1 1-66.88 0V289.6a33.44 33.44 0 1 1 66.88 0z m133.68 0a33.44 33.44 0 1 1-66.88 0V289.6a33.44 33.44 0 1 1 66.88 0zM800 936H240a40 40 0 0 0 0 80h560a40 40 0 0 0 0-80z" fill="#fc0122"></path></svg>
                      <div class="flowchart__tag flowchart__tag--accent flowchart__tag--app" style="top: 33%;">{{ $t('home.flowchart.scada') }}</div>
                      <div class="flowchart__tag flowchart__tag--accent flowchart__tag--app" style="top: 60%;">{{ $t('home.flowchart.visualScreen') }}</div>
                    </div>
                  </div>
                  <div class="flowchart__row">
                    <div class="flowchart__app-panel">
                      <div class="flowchart__caption flowchart__caption--accent">{{ $t('home.flowchart.customization') }}</div>
                      <svg style="position: absolute; top: 40%; left: 15%;" class="icon" viewBox="0 0 1024 1024" width="18%" height="18%"><path d="M861.376 16.448c37.12 0 66.56 30.08 66.56 67.2v869.76c0 36.48-29.44 66.56-66.56 66.56h-284.16c-37.12 0-67.2-30.08-67.2-66.56v-295.68h167.04v-83.84h-167.04v-111.36h167.04v-83.84h-167.04v-111.36h167.04v-83.84h-167.04v-99.84c0-37.12 30.08-67.2 67.2-67.2z m-72.32 822.4c0-38.4-31.36-69.76-69.76-69.76-38.4 0-69.76 31.36-69.76 69.76 0 38.4 31.36 69.76 69.76 69.76 38.4 0 69.76-31.36 69.76-69.76z" fill="#fc0122"></path><path d="M91.84 824.896h279.04v-501.76h-279.04v501.76z" fill="rgba(255, 102, 102, 1)"></path><path d="M91.84 953.344c0 36.48 30.08 66.56 67.2 66.56h144.64c37.12 0 67.2-30.08 67.2-66.56v-44.8h-279.04v44.8zM370.88 239.168L231.36 16.448l-139.52 222.72h279.04z" fill="#fc0122"></path></svg>
                      <div class="flowchart__tag flowchart__tag--accent flowchart__tag--app" style="top: 42%;">{{ $t('home.flowchart.customFeature') }}</div>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
        <div class="home-overview__preview">
          <div class="home-section-title">
            <div class="home-section-title__marker"></div>
            <span>{{ $t('home.overview.dataFlow') }}</span>
          </div>
          <div class="home-overview__preview-shell">
            <div class="data-flow">
              <div
                v-for="(step, index) in dataFlowSteps"
                :key="step.title"
                class="data-flow__item"
              >
                <div class="data-flow__node">
                  <span class="data-flow__index">{{ index + 1 }}</span>
                </div>
                <div class="data-flow__content">
                  <div class="data-flow__title">{{ step.title }}</div>
                  <div v-if="step.menuPath && step.menuPath.length" class="data-flow__menu">
                    <i class="el-icon-position"></i>
                    <span>{{ step.menuPath.join(menuPathSeparator) }}</span>
                  </div>
                  <div v-if="step.menuPaths && step.menuPaths.length" class="data-flow__menus">
                    <div v-for="(path, pathIndex) in step.menuPaths" :key="pathIndex" class="data-flow__menu">
                      <i class="el-icon-position"></i>
                      <span>{{ path.join(menuPathSeparator) }}</span>
                    </div>
                  </div>
                  <div class="data-flow__desc">{{ step.desc }}</div>
                  <div v-if="step.tags && step.tags.length" class="data-flow__tags">
                    <span v-for="tag in step.tags" :key="tag" class="data-flow__tag">{{ tag }}</span>
                  </div>
                </div>
                <div v-if="index < dataFlowSteps.length - 1" class="data-flow__connector">
                  <div class="data-flow__connector-line"></div>
                  <div class="data-flow__connector-head"></div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

  </div>
</template>

<script>
import sceneImg1 from '@/assets/images/home/1.png'
import sceneImg2 from '@/assets/images/home/2.png'
import sceneImg3 from '@/assets/images/home/3.png'
import sceneImg4 from '@/assets/images/home/4.png'
import sceneImg5 from '@/assets/images/home/5.png'
import sceneImg6 from '@/assets/images/home/6.png'
import sceneImg7 from '@/assets/images/home/7.png'

const SCENE_IMAGE_SOURCES = [
  { key: 'renewable', src: sceneImg7 },
  { key: 'factory', src: sceneImg6 },
  { key: 'building', src: sceneImg4 },
  { key: 'hvac', src: sceneImg2 },
  { key: 'cabinet', src: sceneImg3 },
  { key: 'energy', src: sceneImg1 },
  { key: 'transmit', src: sceneImg5 }
]

export default {
  name: 'Index',
  data() {
    return {
      now: new Date(),
      clockTimer: null
    }
  },
  computed: {
    menuPathSeparator() {
      return this.$t('home.menu.separator')
    },
    sceneImages() {
      return SCENE_IMAGE_SOURCES.map((item) => ({
        ...item,
        alt: this.$t(`home.scene.${item.key}`)
      }))
    },
    dataFlowSteps() {
      const translatePath = (keys) => keys.map((key) => this.$t(`home.menu.${key}`))
      return [
        {
          title: this.$t('home.steps.addDevice.title'),
          desc: this.$t('home.steps.addDevice.desc'),
          menuPath: translatePath(['deviceMgmt', 'deviceList'])
        },
        {
          title: this.$t('home.steps.configTemplate.title'),
          desc: this.$t('home.steps.configTemplate.desc'),
          menuPath: translatePath(['deviceMgmt', 'varTemplate'])
        },
        {
          title: this.$t('home.steps.deviceAccess.title'),
          desc: this.$t('home.steps.deviceAccess.desc'),
          menuPath: translatePath(['deviceMgmt', 'deviceList', 'deviceDetail', 'deviceAccess'])
        },
        {
          title: this.$t('home.steps.viewData.title'),
          desc: this.$t('home.steps.viewData.desc'),
          menuPaths: [
            translatePath(['deviceMgmt', 'deviceList', 'deviceDetail']),
            translatePath(['dataCenter', 'historyData'])
          ]
        }
      ]
    },
    heroGreeting() {
      const hour = this.now.getHours()
      if (hour < 12) return this.$t('home.hero.greeting.morning')
      if (hour < 18) return this.$t('home.hero.greeting.afternoon')
      return this.$t('home.hero.greeting.evening')
    },
    heroDate() {
      const weekdays = this.$t('home.hero.weekdays')
      const year = this.now.getFullYear()
      const month = this.now.getMonth() + 1
      const day = this.now.getDate()
      return this.$t('home.hero.dateFormat', {
        year,
        month,
        day,
        weekday: weekdays[this.now.getDay()]
      })
    },
    heroTime() {
      const pad = (n) => String(n).padStart(2, '0')
      return `${pad(this.now.getHours())}:${pad(this.now.getMinutes())}:${pad(this.now.getSeconds())}`
    }
  },
  mounted() {
    this.clockTimer = setInterval(() => {
      this.now = new Date()
    }, 1000)
  },
  beforeDestroy() {
    if (this.clockTimer) {
      clearInterval(this.clockTimer)
    }
  },
}

</script>

<style scoped lang="scss">
.home-page {
  --home-primary: var(--color-primary, #0267d4);
  --home-text: #1f2937;
  --home-text-secondary: #6b7280;
  --home-border: rgba(148, 163, 184, 0.28);
  --home-card-bg: #ffffff;
  --home-radius: 12px;
  --home-shadow: 0 8px 24px rgba(15, 23, 42, 0.06);
}

.app-container {
  width: 100%;
  padding: 20px;
}

.home-hero {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 20px;
  padding: 22px 24px;
  border-radius: var(--home-radius);
  background: linear-gradient(135deg, #f8fbff, #ffffff 52%, #f3f8ff);
  border: 1px solid var(--home-border);
  box-shadow: var(--home-shadow);
}

.home-hero__content {
  min-width: 0;
}

.home-hero__title {
  margin: 0 0 8px;
  font-family: -apple-system, BlinkMacSystemFont, 'SF Pro Display', 'PingFang SC', 'Helvetica Neue', sans-serif;
  font-size: 28px;
  font-weight: 600;
  color: var(--home-text);
  letter-spacing: -0.03em;
  line-height: 1.2;
}

.home-hero__subtitle {
  margin: 0;
  max-width: 640px;
  font-family: -apple-system, BlinkMacSystemFont, 'SF Pro Text', 'PingFang SC', 'Helvetica Neue', sans-serif;
  font-size: 14px;
  line-height: 1.65;
  color: var(--home-text-secondary);
}

.home-hero__meta {
  flex-shrink: 0;
  min-width: 148px;
  padding: 12px 16px;
  text-align: right;
  background: rgba(255, 255, 255, 0.86);
  border: 0.5px solid rgba(15, 23, 42, 0.08);
  border-radius: 10px;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.04);
}

.home-hero__clock {
  font-family: -apple-system, BlinkMacSystemFont, 'SF Pro Display', 'PingFang SC', 'Helvetica Neue', sans-serif;
  font-size: 22px;
  font-weight: 600;
  line-height: 1.2;
  color: var(--home-primary);
  font-variant-numeric: tabular-nums;
  letter-spacing: -0.02em;
}

.home-hero__date {
  margin-top: 6px;
  font-family: -apple-system, BlinkMacSystemFont, 'SF Pro Text', 'PingFang SC', 'Helvetica Neue', sans-serif;
  font-size: 12px;
  line-height: 1.4;
  color: var(--home-text-secondary);
  font-variant-numeric: tabular-nums;
}

.home-overview {
  margin-bottom: 20px;
  /* 锚点滚动后与视口顶部留一点空隙，不贴边 */
  padding: 12px 12px 16px;
  border-radius: var(--home-radius);
  background: var(--home-card-bg);
  border: 1px solid var(--home-border);
  box-shadow: var(--home-shadow);
}

.home-overview__body {
  display: grid;
  grid-template-columns: 7fr 3fr;
  gap: 16px;
  align-items: stretch;
}

.home-overview__flowchart,
.home-overview__preview {
  min-width: 0;
  min-height: 0;
  height: 100%;
  display: flex;
  flex-direction: column;
}

.home-section-title {
  display: flex;
  align-items: center;
  height: auto;
  margin: 0 0 12px;
  padding: 0 4px;
  color: var(--home-text);
  font-size: 15px;
  font-weight: 600;
  line-height: 1.4;
}

.home-section-title__marker {
  width: 4px;
  height: 16px;
  margin: 0 10px 0 0;
  background: linear-gradient(180deg, var(--color-primary) 0%, var(--color-primary-light-3) 100%);
  border-radius: 999px;
}

.home-overview__flowchart-shell {
  width: 100%;
  aspect-ratio: 1972 / 1108;
  min-height: 380px;
  border: 1px solid var(--home-border);
  border-radius: 8px;
  background: #fff;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.home-overview__preview-shell {
  flex: 1;
  min-height: 0;
  border: 1px solid var(--home-border);
  border-radius: 8px;
  overflow: auto;
  background: #f8fafc;
  padding: 16px 14px;
}

.data-flow {
  display: flex;
  flex-direction: column;
  gap: 0;
  --data-flow-index-size: 20px;
  --data-flow-connector-gap: 12px;
}

.data-flow__item {
  position: relative;
  display: flex;
  gap: 12px;
  padding-bottom: 20px;
}

.data-flow__item:last-child {
  padding-bottom: 0;
}

.data-flow__node {
  flex-shrink: 0;
  width: var(--data-flow-index-size);
  display: flex;
  justify-content: center;
}

.data-flow__index {
  width: var(--data-flow-index-size);
  height: var(--data-flow-index-size);
  border-radius: 50%;
  background: var(--home-primary);
  color: #fff;
  font-size: 13px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 2px 8px rgba(2, 103, 212, 0.25);
}

.data-flow__content {
  flex: 1;
  min-width: 0;
  padding: 2px 0 0;
}

.data-flow__title {
  font-size: 14px;
  font-weight: 600;
  color: var(--home-text);
  line-height: 1.4;
  margin-bottom: 4px;
}

.data-flow__menu {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  margin-bottom: 6px;
  padding: 2px 8px;
  font-size: 11px;
  line-height: 1.5;
  color: var(--color-primary);
  background: var(--color-primary-light-9);
  border: 1px solid var(--color-primary-light-7);
  border-radius: 4px;

  i {
    flex-shrink: 0;
    font-size: 12px;
  }
}

.data-flow__menus {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 4px;
  margin-bottom: 6px;
}

.data-flow__desc {
  font-size: 12px;
  line-height: 1.6;
  color: var(--home-text-secondary);
}

.data-flow__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 8px;
}

.data-flow__tag {
  padding: 2px 8px;
  font-size: 11px;
  line-height: 1.5;
  color: var(--home-primary);
  background: rgba(2, 103, 212, 0.08);
  border: 1px solid rgba(2, 103, 212, 0.15);
  border-radius: 4px;
}

.data-flow__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 14px;
  margin-top: 8px;
}

.data-flow__action-btn {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 0;
  border: none;
  background: none;
  font-size: 12px;
  line-height: 1.5;
  color: var(--home-primary);
  cursor: pointer;

  &:hover {
    color: #3b8beb;
    text-decoration: underline;
  }

  i {
    font-size: 13px;
  }
}

.home-topic-dialog__section + .home-topic-dialog__section {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px dashed rgba(148, 163, 184, 0.35);
}

.home-topic-dialog__section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 6px;
}

.home-topic-dialog__section-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--home-text);
}

.home-topic-dialog__direction {
  flex-shrink: 0;
  padding: 2px 8px;
  font-size: 11px;
  line-height: 1.5;
  color: #0369a1;
  background: rgba(2, 103, 212, 0.08);
  border: 1px solid rgba(2, 103, 212, 0.12);
  border-radius: 999px;
}

.home-topic-dialog__section-desc {
  margin: 0 0 8px;
  font-size: 12px;
  line-height: 1.6;
  color: var(--home-text-secondary);
}

.home-json-dialog__notice {
  display: flex;
  gap: 10px;
  margin: 0 0 14px;
  padding: 12px 14px;
  background: linear-gradient(135deg, #eff6ff 0%, #f0f9ff 100%);
  border: 1px solid rgba(2, 103, 212, 0.18);
  border-left: 4px solid var(--home-primary);
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(2, 103, 212, 0.08);
}

.home-json-dialog__notice-icon {
  flex-shrink: 0;
  margin-top: 2px;
  font-size: 16px;
  color: var(--home-primary);
}

.home-json-dialog__notice-text {
  margin: 0;
  font-size: 13px;
  line-height: 1.7;
  color: #334155;
}

.home-json-dialog__field {
  font-weight: 700;
  color: var(--home-primary);
}

.home-json-dialog__keyword {
  font-weight: 600;
  color: #0369a1;
}

.home-json-dialog__example + .home-json-dialog__example {
  margin-top: 14px;
}

.home-json-dialog__label {
  margin-bottom: 6px;
  font-size: 12px;
  font-weight: 600;
  color: var(--home-text);
}

.home-json-dialog__code {
  margin: 0;
  padding: 12px 14px;
  font-size: 12px;
  line-height: 1.6;
  color: #e2e8f0;
  background: #1e293b;
  border-radius: 8px;
  overflow-x: auto;
  white-space: pre;
  font-family: Menlo, Monaco, Consolas, 'Courier New', monospace;
}

.data-flow__connector {
  position: absolute;
  left: calc(var(--data-flow-index-size) / 2 - 1px);
  top: calc(var(--data-flow-index-size) + var(--data-flow-connector-gap));
  bottom: var(--data-flow-connector-gap);
  width: 2px;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.data-flow__connector-line {
  flex: 1;
  width: 2px;
  border-radius: 999px;
  background: repeating-linear-gradient(
    to bottom,
    var(--home-primary) 0,
    var(--home-primary) 4px,
    transparent 4px,
    transparent 8px
  );
  animation: dataFlowPulse 1.2s linear infinite;
}

.data-flow__connector-head {
  width: 0;
  height: 0;
  margin-top: 4px;
  border-left: 4px solid transparent;
  border-right: 4px solid transparent;
  border-top: 6px solid var(--home-primary);
}

@keyframes dataFlowPulse {
  0% {
    background-position: 0 0;
  }
  100% {
    background-position: 0 8px;
  }
}

.flowchart {
  width: 100%;
  flex: 1;
  min-height: 0;
  user-select: none;
  display: flex;
  flex-wrap: nowrap;
  align-items: stretch;
  overflow: hidden;
  container-type: size;
  container-name: flowchart;
  --flow-thickness: 2px;
  --flow-dash-len: 4px;
  --flow-gap-len: 4px;
  --flow-cycle: 8px;
  --flow-head-size: 5.5px;
  --flow-head-half: 3.5px;
  --flow-duration: 1.2s;
}

.flowchart__stage {
  width: 20%;
  height: 100%;
  padding: 30px 0;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.flowchart__stage--scene {
  background-color: rgba(234, 250, 219, 1);
}

.flowchart__stage--device {
  position: relative;
  background-color: rgba(228, 237, 255, 1);
}

.flowchart__stage--integration {
  background-color: rgba(246, 218, 231, 1);
}

.flowchart__stage--application {
  background-color: rgba(252, 229, 213, 1);
}

.flowchart__stage-title {
  width: fit-content;
  max-width: calc(100% - 8px);
  height: auto;
  min-height: 18px;
  margin: 0 auto 10%;
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: clamp(4px, 1cqi, 7px);
  box-sizing: border-box;
  padding: clamp(3px, 0.8cqh, 5px) clamp(8px, 1.8cqi, 12px);
  font-family: -apple-system, BlinkMacSystemFont, 'SF Pro Display', 'PingFang SC', 'Helvetica Neue', sans-serif;
  font-size: clamp(9px, 0.85vw, 12px);
  font-weight: 600;
  letter-spacing: -0.01em;
  line-height: 1.25;
  white-space: nowrap;
  border-radius: clamp(5px, 1.2cqi, 8px);
  border: 0.5px solid rgba(15, 23, 42, 0.08);
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.05);
  color: #1d1d1f;
  background: rgba(255, 255, 255, 0.82);

  &::before {
    content: '';
    flex-shrink: 0;
    width: clamp(2px, 0.5cqi, 3px);
    height: clamp(10px, 2.6cqh, 15px);
    border-radius: 999px;
    background: #86868b;
  }
}

.flowchart__stage--scene .flowchart__stage-title {
  color: #1d3d24;
  border-color: rgba(52, 199, 89, 0.18);
  background: rgba(255, 255, 255, 0.78);

  &::before {
    background: linear-gradient(180deg, #34c759 0%, #248a3d 100%);
  }
}

.flowchart__stage--device .flowchart__stage-title {
  color: #003d7a;
  border-color: rgba(0, 113, 227, 0.16);
  background: rgba(255, 255, 255, 0.78);

  &::before {
    background: linear-gradient(180deg, #0a84ff 0%, #0071e3 100%);
  }
}

.flowchart__stage--integration .flowchart__stage-title {
  color: #6b1238;
  border-color: rgba(255, 51, 153, 0.16);
  background: rgba(255, 255, 255, 0.78);

  &::before {
    background: linear-gradient(180deg, #ff2d87 0%, #d81b7a 100%);
  }
}

.flowchart__stage--application .flowchart__stage-title {
  color: #7a2e00;
  border-color: rgba(255, 149, 0, 0.18);
  background: rgba(255, 255, 255, 0.78);

  &::before {
    background: linear-gradient(180deg, #ff9500 0%, #c93400 100%);
  }
}

.flowchart__connector {
  width: 8%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0 clamp(1px, 0.6cqi, 8px);
  box-sizing: border-box;
}

.flowchart__lane {
  width: 100%;
  height: auto;
  display: flex;
  flex-direction: column;
  align-items: stretch;
  justify-content: center;
  gap: 20px;
}

.flowchart__lane-label {
  flex-shrink: 0;
  text-align: center;
  font-size: clamp(7px, 1.15cqi, 13px);
  font-weight: 600;
  line-height: 1.2;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.flowchart__lane-label--green {
  color: #00cc00;
}

.flowchart__lane-label--blue {
  color: #0071e3;
}

.flowchart__lane-label--pink {
  color: #ff3399;
}

.flowchart__lane-arrow {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  width: 100%;

  .flow-arrow {
    width: 100%;
  }
}

.flowchart__body {
  width: 80%;
  flex: 1;
  min-height: 0;
  margin: 0 auto;
}

.flowchart__stage--scene .flowchart__body {
  background-color: #ffffff;
  position: relative;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  padding: clamp(4px, 1.2cqi, 8px);
  box-sizing: border-box;
}

.flowchart__scene-gallery {
  flex: 1;
  min-height: 0;
  width: 100%;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  grid-template-rows: 1.15fr 1fr 1fr 0.95fr 0.75fr;
  gap: clamp(3px, 0.9cqi, 6px);
}

.flowchart__scene-card {
  min-width: 0;
  min-height: 0;
  overflow: hidden;
  border-radius: clamp(3px, 0.7cqi, 6px);
  background: #f8fafc;
  border: 0.5px solid rgba(148, 163, 184, 0.2);
  display: flex;
  align-items: center;
  justify-content: center;

  img {
    width: 100%;
    height: 100%;
    object-fit: contain;
    display: block;
  }
}

.flowchart__scene-card--renewable {
  grid-column: 1 / -1;
  grid-row: 1;
}

.flowchart__scene-card--factory {
  grid-column: 1;
  grid-row: 2;
}

.flowchart__scene-card--building {
  grid-column: 2;
  grid-row: 2;
}

.flowchart__scene-card--hvac {
  grid-column: 1;
  grid-row: 3;
}

.flowchart__scene-card--cabinet {
  grid-column: 2;
  grid-row: 3 / 5;
}

.flowchart__scene-card--energy {
  grid-column: 1;
  grid-row: 4;
}

.flowchart__scene-card--transmit {
  grid-column: 1 / -1;
  grid-row: 5;
}

.flowchart__stage--device .flowchart__body,
.flowchart__stage--integration .flowchart__body,
.flowchart__stage--application .flowchart__body {
  display: flex;
  flex-direction: column;
  justify-content: space-evenly;
}

.flowchart__row {
  position: relative;
  container-type: size;
  container-name: flowchart-row;
  --flowchart-tag-font: clamp(8px, 9cqh, 11px);
  --app-tag-height: clamp(14px, 16cqh, 22px);
}

.flowchart__stage--device .flowchart__row {
  background-color: #ffffff;
  --flowchart-tag-font: clamp(8px, 15cqh, 11px);
}

.flowchart__stage--device .flowchart__row:first-child {
  display: flex;
  width: 100%;
  height: clamp(60px, 20%, 120px);

  .flowchart__cell:first-child .flowchart__tag--cell {
    left: 74%;
  }

  .flowchart__cell:last-child .flowchart__tag--cell {
    left: 26%;
  }
}

.flowchart__stage--device .flowchart__row:not(:first-child) {
  height: 20%;
}

.flowchart__stage--integration .flowchart__row {
  width: 100%;
  height: clamp(90px, 30%, 140px);
  flex-shrink: 0;
  background-color: #ffffff;
}

.flowchart__stage--application .flowchart__row {
  width: 100%;
  height: 30%;
  background-color: #ffffff;
}

.flowchart__stage--device .flowchart__row:first-child .flowchart__cell {
  overflow: visible;
}

.flowchart__cell {
  width: 100%;
  position: relative;
}

.flowchart__app-panel {
  width: 100%;
  height: clamp(70px, 100%, 140px);
  position: relative;
  container-type: size;
  container-name: flowchart-app-panel;
  --app-caption-font: clamp(8px, 8.5cqh, 10px);
  --app-caption-pad-y: clamp(2px, 1.5cqh, 4px);
  --app-caption-pad-x: clamp(5px, 2.5cqi, 12px);
  --app-caption-gap: clamp(2px, 1.5cqh, 5px);
  --app-caption-radius: clamp(4px, 1.8cqh, 6px);
  --app-caption-bar-w: clamp(2px, 0.55cqi, 3px);
  --app-caption-bar-h: clamp(8px, 9cqh, 13px);

  .flowchart__caption--accent {
    gap: var(--app-caption-gap);
    padding: var(--app-caption-pad-y) var(--app-caption-pad-x);
    font-size: var(--app-caption-font);
    border-radius: var(--app-caption-radius);

    &::before {
      width: var(--app-caption-bar-w);
      height: var(--app-caption-bar-h);
    }
  }
}

.flowchart__caption {
  font-size: clamp(7px, 1.15cqi, 13px);
  font-weight: 600;
  white-space: nowrap;

  &:not(.flowchart__caption--accent):not(.flowchart__caption--template) {
    width: 100%;
    overflow: hidden;
  }
}

.flowchart__caption--template {
  position: absolute;
  left: 20%;
  top: 25%;
}

.flowchart__caption--accent {
  position: absolute;
  top: clamp(1px, 3cqh, 5px);
  left: clamp(1px, 2cqi, 5px);
  z-index: 1;
  display: inline-flex;
  align-items: center;
  width: fit-content;
  max-width: calc(100% - clamp(8px, 2cqi, 16px));
  overflow: visible;
  font-family: -apple-system, BlinkMacSystemFont, 'SF Pro Text', 'PingFang SC', 'Helvetica Neue', sans-serif;
  font-weight: 600;
  font-size: clamp(8px, 0.72vw, 11px);
  letter-spacing: -0.01em;
  line-height: 1.3;
  padding: clamp(2px, 0.25vw, 4px) clamp(5px, 0.5vw, 10px);
  border-radius: clamp(4px, 0.35vw, 6px);
  color: #c2410c;
  white-space: nowrap;
  background: rgba(255, 248, 237, 0.96);
  border: 1px solid rgba(245, 158, 11, 0.24);
  box-shadow: 0 2px 5px rgba(194, 65, 12, 0.08);

  &::before {
    content: '';
    flex-shrink: 0;
    border-radius: 999px;
    width: clamp(2px, 0.14vw, 3px);
    height: clamp(8px, 0.75vw, 13px);
    background: linear-gradient(180deg, #ff9500 0%, #ff6b00 100%);
  }
}

.flowchart__tag {
  width: max-content;
  max-width: calc(100% - 8px);
  min-width: 0;
  height: var(--app-tag-height);
  padding-inline: clamp(4px, 1.2cqi, 8px);
  font-family: -apple-system, BlinkMacSystemFont, 'SF Pro Text', 'PingFang SC', 'Helvetica Neue', sans-serif;
  font-size: var(--flowchart-tag-font);
  font-weight: 500;
  letter-spacing: -0.02em;
  line-height: 1.2;
  white-space: nowrap;
  border-radius: 999px;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.05);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  box-sizing: border-box;
  flex-shrink: 0;
}

.flowchart__tag--center {
  position: absolute;
  left: 50%;
  transform: translateX(-50%);
}

.flowchart__tag--cell {
  position: absolute;
  left: 50%;
  top: 65%;
  width: max-content;
  /* 英文标签（Variable Template 等）比中文长，限制在单元格内并允许折行，避免顶出卡片 */
  max-width: calc(100% - 4px);
  height: auto;
  min-height: clamp(18px, 18cqh, 22px);
  padding-block: clamp(1px, 0.6cqh, 3px);
  line-height: 1.15;
  white-space: normal;
  text-align: center;
  transform: translateX(-50%);
}

.flowchart__tag--app {
  position: absolute;
  left: 38% !important;
  width: max-content;
  max-width: calc(62% - 4px);
  font-size: clamp(7px, 5.6cqi, 10px);
}

.flowchart__tag--blue,
.flowchart__tag--pink,
.flowchart__tag--accent {
  width: max-content;
  min-width: 0;
}

/* Keep the device and integration pills consistent with the application pills. */
.flowchart__tag--blue,
.flowchart__tag--pink {
  font-size: clamp(7px, 5.6cqi, 10px);
}

.flowchart__tag--blue {
  color: #0071e3;
  background: rgba(0, 113, 227, 0.1);
  border: 0.5px solid rgba(0, 113, 227, 0.16);
  height: clamp(14px, 1.2vw, 22px);
  font-size: clamp(7px, 5.6cqi, 10px);
}

.flowchart__tag--blue.flowchart__tag--cell {
  width: max-content;
  max-width: calc(100% - 4px);
  height: auto;
  min-height: clamp(14px, 1.2vw, 22px);
}

.flowchart__tag--pink {
  color: #d81b7a;
  background: rgba(255, 51, 153, 0.1);
  border: 0.5px solid rgba(255, 51, 153, 0.18);
}

.flowchart__tag--accent {
  color: #c93400;
  background: rgba(255, 149, 0, 0.12);
  border: 0.5px solid rgba(255, 149, 0, 0.22);
}

.flowchart__spacer {
  height: clamp(12px, 18cqh, 40px);
}

.flow-arrow {
  position: relative;
  z-index: 999;
  display: flex;
  align-items: center;
  width: 100%;
  flex-shrink: 0;
  overflow: hidden;
}

.flow-arrow--vertical {
  position: absolute;
  transform: rotate(90deg);
  transform-origin: center center;
}

.flow-arrow--device-top {
  width: clamp(16px, 9cqh, 100px);
  top: 40.5%;
}

.flow-arrow--device-bottom {
  width: clamp(16px, 9cqh, 100px);
  top: 65%;
}

.flow-arrow--template {
  position: absolute;
  left: 10%;
  top: 45%;
  width: 80%;
}

.flow-arrow--green {
  --flow-color: #4fde27;
}

.flow-arrow--blue {
  --flow-color: #2b7cf3;
}

.flow-arrow--pink {
  --flow-color: #ff11d7;
}

.flow-arrow--dark-blue {
  --flow-color: #13227a;
}

.flow-arrow__line {
  flex: 1;
  min-width: 0;
  height: var(--flow-thickness);
  margin-right: calc(var(--flow-gap-len) * -1);
  background-color: var(--flow-color, var(--home-primary));
  -webkit-mask-image: repeating-linear-gradient(
    to right,
    #000 0,
    #000 var(--flow-dash-len),
    transparent var(--flow-dash-len),
    transparent var(--flow-cycle)
  );
  mask-image: repeating-linear-gradient(
    to right,
    #000 0,
    #000 var(--flow-dash-len),
    transparent var(--flow-dash-len),
    transparent var(--flow-cycle)
  );
  -webkit-mask-size: var(--flow-cycle) 100%;
  mask-size: var(--flow-cycle) 100%;
  -webkit-mask-repeat: repeat-x;
  mask-repeat: repeat-x;
  animation: flowDashes var(--flow-duration) linear infinite;
}

.flow-arrow__head {
  position: relative;
  z-index: 1;
  flex-shrink: 0;
  width: 0;
  height: 0;
  border-top: var(--flow-head-half) solid transparent;
  border-bottom: var(--flow-head-half) solid transparent;
  border-left: var(--flow-head-size) solid var(--flow-color, var(--home-primary));
}

@keyframes flowDashes {
  0% {
    -webkit-mask-position: 0 0;
    mask-position: 0 0;
  }
  100% {
    -webkit-mask-position: var(--flow-cycle) 0;
    mask-position: var(--flow-cycle) 0;
  }
}

.icon {
  fill: #0064C8;
}

@supports not (container-type: size) {
  .flowchart {
    --flow-thickness: 2px;
    --flow-dash-len: 4px;
    --flow-gap-len: 4px;
    --flow-cycle: 8px;
    --flow-head-size: 5.5px;
    --flow-head-half: 3.5px;
  }

  .flowchart__lane-label {
    font-size: clamp(7px, 0.8vw, 13px);
  }

  .flowchart__stage-title {
    font-size: clamp(9px, 0.8vw, 12px);
    padding: clamp(3px, 0.35vw, 6px) clamp(8px, 0.65vw, 14px);
    gap: clamp(4px, 0.35vw, 7px);

    &::before {
      width: clamp(2px, 0.14vw, 3px);
      height: clamp(10px, 0.85vw, 15px);
    }
  }

  .flow-arrow--device-top,
  .flow-arrow--device-bottom {
    width: clamp(16px, 2.2vw, 100px);
  }

  .flowchart__spacer {
    height: clamp(12px, 2.5vw, 40px);
  }

  .flowchart__row {
    --flowchart-tag-font: clamp(7px, 0.85vw, 11px);
  }

  .flowchart__app-panel {
    --app-caption-font: clamp(8px, 0.75vw, 12px);
    --app-caption-pad-y: clamp(2px, 0.3vw, 4px);
    --app-caption-pad-x: clamp(5px, 0.5vw, 12px);
    --app-caption-gap: clamp(2px, 0.28vw, 5px);
    --app-caption-radius: clamp(4px, 0.35vw, 6px);
    --app-caption-bar-w: clamp(2px, 0.14vw, 3px);
    --app-caption-bar-h: clamp(8px, 0.75vw, 13px);
    --app-tag-font: clamp(8px, 0.85vw, 13px);
    --app-tag-height: clamp(14px, 1.2vw, 22px);
  }
}

@media (max-width: 1200px) {
  .home-hero {
    flex-direction: column;
    align-items: flex-start;
  }

  .home-hero__meta {
    width: 100%;
    text-align: left;
  }

  .home-hero__title {
    font-size: 24px;
  }

  .home-hero__clock {
    font-size: 20px;
  }

  .home-overview__body {
    grid-template-columns: 1fr;
  }

  .home-overview__flowchart-shell {
    aspect-ratio: auto;
    min-height: 320px;
  }

  .home-overview__preview-shell {
    min-height: 320px;
  }
}
</style>
