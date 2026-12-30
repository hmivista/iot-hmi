<template>
  <div>
    <!-- 地图选择对话框 -->
    <el-dialog
      :title="$t('mapSelector.title')"
      :visible="visible"
      width="800px"
      append-to-body
      class="map-dialog"
      @close="handleClose"
    >
      <div class="map-container">
        <div class="map-search">
          <!-- 候选列表由组件自己渲染：每项前面带地级市，重名地点（如“东魏家庄村”）能一眼区分 -->
          <el-autocomplete
            :id="searchInputId"
            v-model="searchKeyword"
            :fetch-suggestions="querySearch"
            :placeholder="$t('mapSelector.searchPlaceholder')"
            prefix-icon="el-icon-search"
            clearable
            size="small"
            :trigger-on-focus="false"
            popper-class="map-sug-popper"
            @select="handleAutoSelect"
            @clear="handleSearchClear"
          >
            <template slot-scope="{ item }">
              <div class="map-sug-item">
                <span v-if="item.cityLabel" class="map-sug-city">{{ item.cityLabel }}</span>
                <span class="map-sug-name">{{ item.name }}</span>
                <span v-if="item.addressLabel" class="map-sug-address">{{ item.addressLabel }}</span>
              </div>
            </template>
          </el-autocomplete>
        </div>
        <div id="map" ref="mapContainer" class="map"></div>
        <div class="map-info" :class="{ 'is-en': $i18n.locale === 'en' }">
          <el-form :model="mapForm" label-width="auto" size="small">
            <el-form-item :label="$t('mapSelector.address')">
              <el-input
                v-model="mapForm.address"
                type="textarea"
                :autosize="{ minRows: 1, maxRows: 3 }"
                readonly
                class="map-address-input"
              />
            </el-form-item>
            <el-form-item :label="$t('mapSelector.longitude')">
              <el-input v-model="mapForm.longitude" readonly />
            </el-form-item>
            <el-form-item :label="$t('mapSelector.latitude')">
              <el-input v-model="mapForm.latitude" readonly />
            </el-form-item>
          </el-form>
        </div>
      </div>
      <div slot="footer" class="dialog-footer">
        <el-button @click="handleClose">{{ $t('common.action.cancel') }}</el-button>
        <el-button type="primary" @click="confirmSelection">{{ $t('mapSelector.confirm') }}</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import AMapLoader from '@amap/amap-jsapi-loader'

export default {
  name: 'MapSelector',
  props: {
    visible: {
      type: Boolean,
      default: false
    },
    longitude: {
      type: [String, Number],
      default: ''
    },
    latitude: {
      type: [String, Number],
      default: ''
    }
  },
  data() {
    return {
      // 地图实例
      map: null,
      // 地图标记
      marker: null,
      // 地图表单数据
      mapForm: {
        longitude: '',
        latitude: '',
        address: ''
      },
      // 地点搜索
      searchKeyword: '',
      searchInputId: 'map-search-input-' + Math.random().toString(36).slice(2),
      // 等待地图容器的重试次数（el-dialog 懒渲染）
      containerRetryCount: 0,
      autoComplete: null,
      // AutoComplete 只用来查询联想数据，输入框本身是隐藏的，
      // 避免高德自带下拉与 el-autocomplete 的候选列表叠加
      autoCompleteInput: null,
      placeSearch: null,
      geocoder: null,
      geocodeSeq: 0
    }
  },
  watch: {
    visible(val) {
      if (val) {
        this.searchKeyword = ''
        this.$nextTick(() => {
          this.initMap()
        })
      }
    },
    longitude(val) {
      if (val) {
        this.mapForm.longitude = String(val)
      }
    },
    latitude(val) {
      if (val) {
        this.mapForm.latitude = String(val)
      }
    }
  },
  methods: {
    /** 初始化地图 */
    initMap() {
      // el-dialog 内容是懒渲染的，首次打开时地图容器可能还没挂到 DOM 上，
      // 直接建图会报 “Map container div not exist”，这里先等容器出现（最多 5 × 100ms）
      if (!this.$refs.mapContainer) {
        if (this.containerRetryCount < 5) {
          this.containerRetryCount += 1
          setTimeout(() => {
            this.initMap()
          }, 100)
        }
        return
      }
      this.containerRetryCount = 0

      // 检查是否已经加载了 AMap
      if (window.AMap && window.AMap.Map) {
        this.createMap();
      } else {
        // 使用 AMapLoader 加载高德地图 JS API
        AMapLoader.load({
          key: '2bf5e6f3fa26823c9a66e31b6ed7c8b7', // 高德地图 key
          version: '2.0', // 使用 2.0 版本
          plugins: ['AMap.ToolBar', 'AMap.Scale', 'AMap.Geocoder', 'AMap.PlaceSearch', 'AMap.AutoComplete'], // 需要的插件
        }).then((AMap) => {
          window.AMap = AMap;
          this.createMap();
        }).catch((e) => {
          this.$message.error(this.$t('mapSelector.loadFailed'));
          console.error('Failed to load AMap script:', e);
        });
      }
    },
    /** 创建地图实例 */
    createMap() {
      // 初始化地图
      if (!this.map) {
        this.map = new window.AMap.Map(this.$refs.mapContainer, {
          zoom: 13,
          center: [116.397428, 39.90923], // 默认北京
          resizeEnable: true,
          showLogo: false, // 隐藏高德地图logo
          showIndoorMap: false // 隐藏室内地图
        })

        // 添加地图点击事件
        this.map.on('click', this.handleMapClick)

        // 添加控件
        window.AMap.plugin('AMap.ToolBar', () => {
          this.map.addControl(new window.AMap.ToolBar())
        })
        window.AMap.plugin('AMap.Scale', () => {
          this.map.addControl(new window.AMap.Scale())
        })
        this.initPlaceSearch()
        this.initAutoComplete()
        this.initGeocoder()
      }

      // 如果已有经纬度，定位到该位置
      if (this.longitude && this.latitude) {
        const lnglat = [parseFloat(this.longitude), parseFloat(this.latitude)]
        this.map.setCenter(lnglat)
        this.addMarker(lnglat)
        this.mapForm.longitude = String(this.longitude)
        this.mapForm.latitude = String(this.latitude)
        // 打开弹窗时已有坐标，也反查一次地址用于展示
        this.reverseGeocode(lnglat)
      } else {
        // 重置地图表单
        this.mapForm = {
          longitude: '',
          latitude: '',
          address: ''
        }
        // 清除标记
        if (this.marker) {
          // 尝试使用多种方法删除标记
          if (typeof this.marker.remove === 'function') {
            this.marker.remove()
          } else if (typeof this.marker.setMap === 'function') {
            this.marker.setMap(null)
          }
          this.marker = null
        }
      }
    },
    /**
     * 初始化联想查询实例。
     *
     * 只借用 AutoComplete 的查询能力，input 绑在一个屏幕外的隐藏输入框上：
     *   ① 候选列表由 el-autocomplete 渲染，可以在每条结果前加地级市前缀；
     *   ② 不再依赖弹窗里输入框的渲染时机（el-dialog 是 append-to-body，
     *      早期按 id 绑定输入框时，首次打开可能输入框还没渲染，表现为“模糊查询没反应”）。
     */
    initAutoComplete() {
      if (!window.AMap || this.autoComplete) return
      const create = () => {
        if (!this.autoCompleteInput) {
          this.autoCompleteInput = document.createElement('input')
          this.autoCompleteInput.type = 'text'
          this.autoCompleteInput.setAttribute('aria-hidden', 'true')
          this.autoCompleteInput.style.position = 'fixed'
          this.autoCompleteInput.style.left = '-9999px'
          this.autoCompleteInput.style.top = '0'
          this.autoCompleteInput.style.width = '1px'
          this.autoCompleteInput.style.opacity = '0'
          document.body.appendChild(this.autoCompleteInput)
        }
        this.autoComplete = new window.AMap.AutoComplete({
          input: this.autoCompleteInput,
          city: '全国',
          citylimit: false
        })
      }
      if (window.AMap.AutoComplete) {
        create()
      } else {
        window.AMap.plugin('AMap.AutoComplete', create)
      }
    },
    /** 联想法可用时返回实例；插件还没就绪时返回 null，由调用方返回空候选 */
    ensureAutoComplete() {
      if (!window.AMap) return null
      if (!this.autoComplete) {
        this.initAutoComplete()
      }
      return this.autoComplete
    },
    /**
     * el-autocomplete 的取数回调：输入 → 高德联想 → 归一化成带市级前缀的候选。
     *
     * @param {string}   queryString 用户输入
     * @param {Function} callback    回填候选列表
     */
    querySearch(queryString, callback) {
      const keyword = (queryString || '').trim()
      if (!keyword) {
        callback([])
        return
      }
      const instance = this.ensureAutoComplete()
      if (!instance) {
        callback([])
        return
      }
      instance.search(keyword, (status, result) => {
        const tips = (status === 'complete' && result && result.tips) || []
        // 只保留真实 POI：高德会把用户输入本身作为一条无 id 的“建议”返回，
        // 这类结果既没有行政区（没有市前缀）也没有坐标，选中后无法定位
        callback(
          tips
            .filter(tip => tip && tip.name && (tip.id || tip.district))
            .map(tip => this.toSuggestion(tip))
        )
      })
    },
    /** 把高德联想结果转成候选项：value 用于输入框回显，cityLabel 用于区分重名地点 */
    toSuggestion(tip) {
      const name = this.plainText(tip.name)
      const address = this.plainText(tip.address)
      return {
        ...tip,
        value: name,
        cityLabel: this.resolveCityLabel(tip),
        addressLabel: (address && address !== name) ? address : ''
      }
    },
    /**
     * 高德接口的空字段有时不是空串而是空数组（例如 address: []），
     * 直接 trim 会抛异常，这里统一转成安全的字符串。
     */
    plainText(value) {
      if (typeof value === 'string') return value.trim()
      if (typeof value === 'number') return String(value)
      if (Array.isArray(value)) return ''
      return ''
    },
    /**
     * 从联想的行政区信息里取地级市。
     *
     * district 常见格式：河北省邢台市隆尧县 / 北京市朝阳区 / 内蒙古自治区呼和浩特市回民区，
     * 统一剥掉省级前缀后取到第一个「市 / 自治州 / 地区 / 盟」；取不到返回空串，候选里就不显示前缀。
     */
    resolveCityLabel(tip) {
      const raw = String((tip && (tip.district || tip.cityname)) || '').trim()
      if (!raw) return ''
      const withoutProvince = raw
        .replace(/^.*?省/, '')
        .replace(/^.*?自治区/, '')
        .trim()
      const matched = withoutProvince.match(/^[^\s]{1,8}?(?:市|自治州|地区|盟)/)
      return matched ? matched[0] : ''
    },
    /** el-autocomplete 选中某条候选：定位并把地址回填到右侧表单 */
    handleAutoSelect(item) {
      if (!item) return
      this.searchKeyword = item.name || this.searchKeyword
      const lnglat = this.normalizeLngLat(item.location)
      if (lnglat) {
        this.applyPoiLocation(lnglat, item)
        return
      }
      // 少数联想结果不带坐标：再用 PlaceSearch 按名称补一次坐标
      this.resolvePoiLocation(item)
    },
    /** 兼容 AMap.LngLat、{lng,lat}、'lng,lat' 三种坐标格式 */
    normalizeLngLat(location) {
      if (!location) return null
      if (typeof location.getLng === 'function' && typeof location.getLat === 'function') {
        return [Number(location.getLng()), Number(location.getLat())]
      }
      if (location.lng !== undefined && location.lat !== undefined) {
        return [Number(location.lng), Number(location.lat)]
      }
      if (typeof location === 'string' && location.indexOf(',') > -1) {
        const parts = location.split(',')
        return [Number(parts[0]), Number(parts[1])]
      }
      return null
    },
    /** 联想结果没有坐标时，用 PlaceSearch 补查 */
    resolvePoiLocation(poi) {
      const keyword = [poi.name, poi.district].filter(Boolean).join(' ')
      if (!keyword || !window.AMap) return
      const run = () => {
        if (!this.placeSearch) return
        this.placeSearch.search(keyword, (status, result) => {
          const pois = (status === 'complete' && result && result.poiList && result.poiList.pois) || []
          const first = pois[0]
          const lnglat = first && this.normalizeLngLat(first.location)
          if (lnglat) {
            this.applyPoiLocation(lnglat, first)
          } else {
            this.$message.info(this.$t('mapSelector.noResult'))
          }
        })
      }
      if (this.placeSearch) {
        run()
        return
      }
      this.initPlaceSearch()
      window.AMap.plugin('AMap.PlaceSearch', run)
    },
    /**
     * 把坐标落到地图，并把行政区 + 详细地址回填到表单。
     *
     * 高德部分 POI 没有 address 字段，此时用 POI 名称兜底，
     * 避免地址栏只剩“河北省邢台市宁晋县”这种没有具体地点的残值。
     */
    applyPoiLocation(lnglat, poi) {
      if (!this.map || !lnglat) return
      this.map.setZoomAndCenter(16, lnglat)
      this.addMarker(lnglat)
      this.mapForm.longitude = Number(lnglat[0]).toFixed(6)
      this.mapForm.latitude = Number(lnglat[1]).toFixed(6)
      const district = this.plainText(poi.district)
      const detail = this.plainText(poi.address)
      const name = this.plainText(poi.name)
      const parts = []
      if (district) parts.push(district)
      if (detail) parts.push(detail)
      else if (name) parts.push(name)
      this.mapForm.address = parts.join(' ') || name
    },
    /** 清空搜索框 */
    handleSearchClear() {
      this.searchKeyword = ''
    },
    /** 初始化地点搜索：只作为联想结果缺坐标时的兜底 */
    initPlaceSearch() {
      if (!window.AMap || this.placeSearch) return
      const create = () => {
        this.placeSearch = new window.AMap.PlaceSearch({
          pageSize: 1,
          pageIndex: 1,
          extensions: 'base'
        })
      }
      if (window.AMap.PlaceSearch) {
        create()
      } else {
        window.AMap.plugin('AMap.PlaceSearch', create)
      }
    },
    /** 初始化逆地理编码：地图选点后把坐标转成地址 */
    initGeocoder() {
      if (!window.AMap || this.geocoder) return
      const create = () => {
        this.geocoder = new window.AMap.Geocoder({
          city: '全国',
          radius: 1000,
          extensions: 'all'
        })
      }
      if (window.AMap.Geocoder) {
        create()
      } else {
        window.AMap.plugin('AMap.Geocoder', create)
      }
    },
    /** 根据坐标反查地址，回填到表单 */
    reverseGeocode(lnglat) {
      if (!lnglat) return
      const longitude = Number(lnglat[0])
      const latitude = Number(lnglat[1])
      const seq = ++this.geocodeSeq
      // 先给一个坐标兜底，避免逆地理编码失败时地址为空
      this.mapForm.address = longitude.toFixed(6) + ',' + latitude.toFixed(6)

      if (!this.geocoder) {
        this.initGeocoder()
      }
      if (!this.geocoder) return

      this.geocoder.getAddress([longitude, latitude], (status, result) => {
        // 快速连续点地图时，只保留最后一次的结果
        if (seq !== this.geocodeSeq) return
        const regeocode = status === 'complete' && result && result.regeocode
        const address = regeocode && regeocode.formattedAddress
        if (address) {
          this.mapForm.address = address
        }
      })
    },
    /** 处理地图点击事件 */
    handleMapClick(e) {
      const lnglat = e.lnglat
      this.addMarker(lnglat)

      const longitude = Number(lnglat.getLng()).toFixed(6)
      const latitude = Number(lnglat.getLat()).toFixed(6)
      this.mapForm.longitude = longitude
      this.mapForm.latitude = latitude
      // 地图选点后反查当前位置地址，回填“请选择或输入地址”
      this.reverseGeocode([longitude, latitude])
    },
    /** 添加地图标记 */
    addMarker(lnglat) {
      // 清除旧标记
      if (this.marker) {
        // 尝试使用多种方法删除标记
        if (typeof this.marker.remove === 'function') {
          this.marker.remove()
        } else if (typeof this.marker.setMap === 'function') {
          this.marker.setMap(null)
        }
        this.marker = null
      }
      
      // 确保地图存在
      if (!this.map) {
        return
      }
      
      // 添加新标记
      this.marker = new window.AMap.Marker({
        position: lnglat,
        draggable: true,
        cursor: 'move'
      })
      
      // 添加标记拖动结束事件
      this.marker.on('dragend', (e) => {
        const lnglat = e.lnglat
        this.handleMapClick({ lnglat })
      })
      
      this.marker.setMap(this.map)
    },
    /** 确认地图选择 */
    confirmSelection() {
      if (!this.mapForm.longitude || !this.mapForm.latitude) {
        this.$message.warning(this.$t('mapSelector.selectTip'))
        return
      }
      
      // 触发选择事件，将选中的经纬度和地址传递给父组件
      this.$emit('select', {
        longitude: this.mapForm.longitude,
        latitude: this.mapForm.latitude,
        address: this.mapForm.address
      })
      
      // 关闭对话框
      this.$emit('close')
    },
    /** 处理关闭对话框 */
    handleClose() {
      this.$emit('close')
    }
  },
  beforeDestroy() {
    // 联想的隐藏输入框挂在 body 上，组件销毁时一并清理，避免残留
    if (this.autoCompleteInput && this.autoCompleteInput.parentNode) {
      this.autoCompleteInput.parentNode.removeChild(this.autoCompleteInput)
    }
    this.autoCompleteInput = null
    this.autoComplete = null
  }
}
</script>

<style lang="scss" scoped>
.map-dialog {
  ::v-deep .el-dialog {
    border-radius: 12px;
    overflow: hidden;
    background: rgba(255, 255, 255, 0.94);
    border: 1px solid rgba(255, 255, 255, 0.85);
    box-shadow:
      0 24px 80px rgba(31, 35, 48, 0.22),
      0 8px 24px rgba(31, 35, 48, 0.08),
      inset 0 1px 0 rgba(255, 255, 255, 0.95);
    backdrop-filter: blur(30px) saturate(180%);
    -webkit-backdrop-filter: blur(30px) saturate(180%);

    .el-dialog__header {
      padding: 18px 24px 16px;
      border-bottom: 1px solid #eef2f7;
    }

    .el-dialog__title {
      color: #1f2d3d;
      font-size: 16px;
      font-weight: 600;
      letter-spacing: 0.2px;
    }

    .el-dialog__headerbtn {
      top: 14px;
      right: 18px;
      width: 32px;
      height: 32px;
      border-radius: 50%;
      transition: background-color 0.2s;

      &:hover {
        background: #f2f6fb;
      }
    }

    .el-dialog__body {
      padding: 16px 24px 18px;
    }

    .el-dialog__footer {
      padding: 14px 24px 18px;
      border-top: 1px solid #eef2f7;
    }
  }

  .map-container {
    position: relative;
  }

  // 搜索框浮在地图左上角，候选由 el-autocomplete 自己渲染
  .map-search {
    position: absolute;
    top: 14px;
    left: 14px;
    z-index: 100;
    width: 360px;
    max-width: calc(100% - 28px);

    ::v-deep .el-autocomplete {
      width: 100%;
    }

    ::v-deep .el-input__inner {
      height: 40px;
      line-height: 40px;
      padding-left: 36px;
      padding-right: 34px;
      border: 1px solid rgba(255, 255, 255, 0.85);
      border-radius: 10px;
      background: rgba(255, 255, 255, 0.82);
      box-shadow:
        0 8px 24px rgba(31, 35, 48, 0.14),
        inset 0 1px 0 rgba(255, 255, 255, 0.95);
      backdrop-filter: blur(20px) saturate(180%);
      -webkit-backdrop-filter: blur(20px) saturate(180%);
      color: #303133;
      transition: border-color 0.2s, box-shadow 0.2s;

      &:focus {
        border-color: var(--color-primary);
        box-shadow:
          0 0 0 2px rgba(2, 103, 212, 0.12),
          0 8px 24px rgba(31, 35, 48, 0.14);
      }
    }

    ::v-deep .el-input__prefix {
      left: 12px;
      color: #8a94a3;
    }

    ::v-deep .el-input__suffix {
      right: 10px;
    }
  }

  .map {
    width: 100%;
    height: 430px;
    border-radius: 10px;
    overflow: hidden;
    border: 1px solid #e6edf5;
    background: #f5f7fa;
  }

  .map-info {
    position: absolute;
    right: 14px;
    bottom: 14px;
    width: 300px;
    max-width: calc(100% - 28px);
    padding: 14px 14px 12px;
    border-radius: 12px;
    background: rgba(255, 255, 255, 0.68);
    border: 1px solid rgba(255, 255, 255, 0.82);
    box-shadow:
      0 16px 40px rgba(31, 35, 48, 0.14),
      0 4px 12px rgba(31, 35, 48, 0.06),
      inset 0 1px 0 rgba(255, 255, 255, 0.95);
    backdrop-filter: blur(40px) saturate(200%);
    -webkit-backdrop-filter: blur(40px) saturate(200%);
    z-index: 100;

    ::v-deep .el-form-item {
      margin-bottom: 10px;

      &:last-child {
        margin-bottom: 0;
      }
    }

    ::v-deep .el-form-item__label {
      width: 40px !important;
      padding-right: 8px;
      color: #606266;
      font-size: 12px;
      line-height: 30px;
    }

    ::v-deep .el-form-item__content {
      margin-left: 40px !important;
    }

    ::v-deep .el-input__inner,
    ::v-deep .el-textarea__inner {
      width: 100%;
      border: 1px solid rgba(220, 227, 236, 0.9);
      border-radius: 7px;
      background: rgba(255, 255, 255, 0.78);
      color: #303133;
      font-size: 12px;
      box-shadow: inset 0 1px 2px rgba(31, 35, 48, 0.03);
    }

    ::v-deep .el-input__inner {
      height: 30px;
      line-height: 30px;
    }

    ::v-deep .el-input.is-disabled .el-input__inner {
      background: rgba(255, 255, 255, 0.72);
      color: #606266;
    }

    ::v-deep .map-address-input .el-textarea__inner {
      padding: 6px 8px;
      line-height: 1.5;
      resize: none;
    }
  }

  // 英文标签更长，单独放宽 label 宽度和卡片宽度，避免 Address 被拆成 Addr/ess
  .map-info.is-en {
    width: 320px;

    ::v-deep .el-form-item__label {
      width: 72px !important;
    }

    ::v-deep .el-form-item__content {
      margin-left: 72px !important;
    }
  }

  /* 隐藏高德地图logo和版权信息 */
  ::v-deep .amap-logo,
  ::v-deep .amap-copyright {
    display: none !important;
  }
}
</style>

<!-- el-autocomplete 的下拉挂在 body 上，scoped 样式作用不到，单独用一个非 scoped 样式块 -->
<style lang="scss">
.map-sug-popper {
  .map-sug-item {
    display: flex;
    align-items: baseline;
    gap: 6px;
    overflow: hidden;
  }

  // 地级市前缀，用来区分同名 POI（如各地都有的“魏家庄村”）
  // 配色跟随主题方案：--color-primary 系列由 html[theme] 注入，12 套配色都通用
  .map-sug-city {
    flex: none;
    padding: 0 6px;
    border-radius: 4px;
    background: var(--color-primary-light-9, rgba(2, 103, 212, 0.08));
    color: var(--color-primary, #0267d4);
    font-size: 12px;
    line-height: 18px;
  }

  .map-sug-name {
    flex: 0 1 auto;
    color: #303133;
    font-size: 13px;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .map-sug-address {
    flex: 0 1 auto;
    color: #909399;
    font-size: 12px;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  li {
    line-height: normal !important;
    padding: 8px 12px !important;
  }
}
</style>
