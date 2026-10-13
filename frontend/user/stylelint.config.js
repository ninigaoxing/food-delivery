export default {
  extends: ['stylelint-config-standard-scss'],
  // .vue 单文件组件需要 postcss-html 解析样式块
  customSyntax: 'postcss-html',
  rules: {
    'selector-class-pattern': null,
    'scss/dollar-variable-pattern': null,
    'no-descending-specificity': null,
  },
}
